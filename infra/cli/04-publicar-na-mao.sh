#!/usr/bin/env bash
#
# Publica as três partes sem depender da pipeline.
#
# Serve para o primeiro deploy, quando a infraestrutura acabou de nascer e o
# GitHub ainda não tem os segredos — e para reprocessar quando a pipeline está
# indisponível.
#
#   ./04-publicar-na-mao.sh [api|importador|web|tudo]
set -euo pipefail

alvo="${1:-tudo}"
cd "$(dirname "$0")/.."
artefatos=$(terraform output -raw bucket_de_artefatos)
site=$(terraform output -raw bucket_do_site)
distribuicao=$(terraform output -raw distribuicao_cloudfront)
api_url=$(terraform output -raw endereco_da_api)
raiz="$(cd ../.. && pwd)"

publicar_api() {
  echo "== API =="
  (cd "$raiz/tabela-precos-api" && ./gradlew build -x test)
  aws s3 cp "$raiz/tabela-precos-api/build/distributions/api.zip" "s3://$artefatos/api.zip"

  # --publish cria uma versão nova; o SnapStart tira o retrato dela em
  # seguida, e só depois vale apontar o apelido.
  versao=$(aws lambda update-function-code \
    --function-name tabela-precos-api \
    --s3-bucket "$artefatos" --s3-key api.zip --publish \
    --query Version --output text)

  echo "Versão $versao publicada. Esperando o SnapStart terminar..."
  aws lambda wait published-version-active \
    --function-name tabela-precos-api --qualifier "$versao"

  aws lambda update-alias --function-name tabela-precos-api \
    --name producao --function-version "$versao" >/dev/null
  echo "Apelido 'producao' agora aponta para a versão $versao."
}

publicar_importador() {
  echo "== Importador =="
  (cd "$raiz/tabela-precos-importador" && ./gradlew :lambda:build -x test)
  aws s3 cp "$raiz/tabela-precos-importador/lambda/build/distributions/importador.zip" \
    "s3://$artefatos/importador.zip"
  aws lambda update-function-code \
    --function-name tabela-precos-importador \
    --s3-bucket "$artefatos" --s3-key importador.zip >/dev/null
  aws lambda wait function-updated --function-name tabela-precos-importador
  echo "Importador atualizado."
}

publicar_web() {
  echo "== Web =="
  (cd "$raiz/tabela-precos-web" && npm ci && VITE_API_URL="$api_url" npm run build)

  # Arquivo com hash no nome pode ficar no cache para sempre; o index.html
  # não, senão o navegador segue carregando a versão antiga depois do deploy.
  aws s3 sync "$raiz/tabela-precos-web/dist" "s3://$site" \
    --delete --exclude index.html \
    --cache-control "public,max-age=31536000,immutable"
  aws s3 cp "$raiz/tabela-precos-web/dist/index.html" "s3://$site/index.html" \
    --cache-control "no-cache"
  aws cloudfront create-invalidation --distribution-id "$distribuicao" --paths "/*" >/dev/null
  echo "Site publicado."
}

case "$alvo" in
  api)        publicar_api ;;
  importador) publicar_importador ;;
  web)        publicar_web ;;
  tudo)       publicar_api; publicar_importador; publicar_web ;;
  *) echo "uso: ./04-publicar-na-mao.sh [api|importador|web|tudo]"; exit 2 ;;
esac
