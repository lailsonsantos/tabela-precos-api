#!/usr/bin/env bash
#
# Quanto o projeto gastou no mês, por serviço.
#
# Rode ao fim de cada sessão de estudo. Um recurso esquecido aparece aqui dias
# antes de aparecer na fatura.
#
# Atenção: cada chamada ao Cost Explorer custa US$ 0,01. É barato, mas não é
# de graça — não coloque isto num laço.
set -euo pipefail

inicio=$(date -u +%Y-%m-01)
fim=$(date -u -v+1m +%Y-%m-01 2>/dev/null || date -u -d "$(date +%Y-%m-01) +1 month" +%Y-%m-01)

echo "Período: $inicio até $fim"
echo

aws ce get-cost-and-usage \
  --time-period "Start=$inicio,End=$fim" \
  --granularity MONTHLY \
  --metrics UnblendedCost \
  --group-by Type=DIMENSION,Key=SERVICE \
  --filter '{"Tags":{"Key":"projeto","Values":["tabela-precos"]}}' \
  --query 'ResultsByTime[0].Groups[].[Keys[0],Metrics.UnblendedCost.Amount]' \
  --output table

echo
echo "Total do projeto no mês:"
aws ce get-cost-and-usage \
  --time-period "Start=$inicio,End=$fim" \
  --granularity MONTHLY \
  --metrics UnblendedCost \
  --filter '{"Tags":{"Key":"projeto","Values":["tabela-precos"]}}' \
  --query 'ResultsByTime[0].Total.UnblendedCost.Amount' \
  --output text
