#!/usr/bin/env bash
#
# Passa as saídas do Terraform para os segredos do GitHub.
#
# Isto é ponte entre dois mundos: o Terraform sabe os ARNs, o GitHub precisa
# deles, e ninguém quer copiar e colar seis valores na interface.
#
# Rode depois do `terraform apply` e depois de:
#   gh auth refresh -h github.com -s workflow
set -euo pipefail

dono="${GITHUB_DONO:-lailsonsantos}"
cd "$(dirname "$0")/.."   # infra/

saida() { terraform output -raw "$1"; }
papel() { terraform output -json papeis_de_deploy | python3 -c "import sys,json;print(json.load(sys.stdin)['$1'])"; }

artefatos=$(saida bucket_de_artefatos)
site=$(saida bucket_do_site)
distribuicao=$(saida distribuicao_cloudfront)
api=$(saida endereco_da_api)

echo "== tabela-precos-api =="
gh secret set AWS_ROLE_ARN      --body "$(papel api)"   --repo "$dono/tabela-precos-api"
gh secret set BUCKET_ARTEFATOS  --body "$artefatos"     --repo "$dono/tabela-precos-api"
gh variable set AWS_HABILITADO  --body true             --repo "$dono/tabela-precos-api"

echo "== tabela-precos-importador =="
gh secret set AWS_ROLE_ARN      --body "$(papel importador)" --repo "$dono/tabela-precos-importador"
gh secret set BUCKET_ARTEFATOS  --body "$artefatos"          --repo "$dono/tabela-precos-importador"
gh variable set AWS_HABILITADO  --body true                  --repo "$dono/tabela-precos-importador"

echo "== tabela-precos-web =="
gh secret set AWS_ROLE_ARN      --body "$(papel web)"   --repo "$dono/tabela-precos-web"
gh secret set BUCKET_SITE       --body "$site"          --repo "$dono/tabela-precos-web"
gh secret set CLOUDFRONT_ID     --body "$distribuicao"  --repo "$dono/tabela-precos-web"
gh secret set API_URL           --body "$api"           --repo "$dono/tabela-precos-web"
gh variable set AWS_HABILITADO  --body true             --repo "$dono/tabela-precos-web"

echo
echo "Pronto. O próximo push na main de cada repositório publica."
