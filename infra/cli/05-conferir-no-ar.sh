#!/usr/bin/env bash
#
# Confere se o que subiu está de pé, sem abrir o console.
set -euo pipefail

cd "$(dirname "$0")/.."
api=$(terraform output -raw endereco_da_api)
site=$(terraform output -raw endereco_do_site)
uploads=$(terraform output -raw bucket_de_uploads)

echo "== Catálogo público =="
curl -s -o /dev/null -w "  %{http_code} em %{time_total}s  $api\n" "${api}catalogo?tamanho=1"
echo "  (a primeira chamada do dia é a partida a frio; rode duas vezes)"
curl -s -o /dev/null -w "  %{http_code} em %{time_total}s  (segunda chamada)\n" "${api}catalogo?tamanho=1"

echo
echo "== Site =="
curl -s -o /dev/null -w "  %{http_code}  $site\n" "$site"

echo
echo "== Funções =="
for funcao in tabela-precos-api tabela-precos-importador; do
  aws lambda get-function-configuration --function-name "$funcao" \
    --query '[FunctionName,Runtime,Architectures[0],MemorySize,LastUpdateStatus]' \
    --output text | sed 's/^/  /'
done

echo
echo "== Últimas planilhas no bucket =="
aws s3 ls "s3://$uploads/tabelas/" --recursive | tail -5 | sed 's/^/  /'

echo
echo "== Erros recentes do importador =="
# start-time em milissegundos: a última hora.
inicio=$(( ($(date +%s) - 3600) * 1000 ))
aws logs filter-log-events \
  --log-group-name /aws/lambda/tabela-precos-importador \
  --start-time "$inicio" \
  --filter-pattern "ERROR" \
  --query 'events[].message' --output text 2>/dev/null | head -20 || echo "  (sem log na última hora)"
