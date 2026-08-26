#!/usr/bin/env bash
#
# Confere se a máquina está pronta para falar com a AWS.
#
# Rode isto antes de qualquer outro script: descobrir que o login venceu no
# meio de um apply é pior do que descobrir agora.
set -euo pipefail

echo "== Ferramentas =="
command -v aws >/dev/null || { echo "AWS CLI não instalada: brew install awscli"; exit 1; }
aws --version

echo
echo "== Identidade =="
if ! identidade=$(aws sts get-caller-identity --output json 2>/dev/null); then
  cat <<'AJUDA'
Sem credenciais.

  aws login

O comando abre o navegador, então tem de ser rodado por uma pessoa. Ele guarda
um token de vida curta em ~/.aws — diferente de access key, que não expira e
vira problema no dia em que vazar.
AJUDA
  exit 1
fi

conta=$(echo "$identidade" | python3 -c "import sys,json;print(json.load(sys.stdin)['Account'])")
arn=$(echo "$identidade" | python3 -c "import sys,json;print(json.load(sys.stdin)['Arn'])")
echo "Conta:  $conta"
echo "Como:   $arn"

echo
echo "== Região =="
regiao=$(aws configure get region || echo "")
if [ -z "$regiao" ]; then
  echo "Nenhuma região padrão. Defina antes de continuar:"
  echo "  aws configure set region us-east-1"
  exit 1
fi
echo "Região: $regiao"
[ "$regiao" = "us-east-1" ] || echo "Aviso: o projeto assume us-east-1, a região mais barata."

echo
echo "== O que já existe com a tag do projeto =="
# Um recurso esquecido de um experimento anterior é a origem mais comum de
# fatura inesperada. Melhor ver agora do que no fim do mês.
aws resourcegroupstaggingapi get-resources \
  --tag-filters Key=projeto,Values=tabela-precos \
  --query 'ResourceTagMappingList[].ResourceARN' \
  --output table 2>/dev/null || echo "(nada encontrado ou API indisponível)"
