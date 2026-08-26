#!/usr/bin/env bash
#
# Desliga tudo e confere que não sobrou nada cobrando.
#
# O `terraform destroy` sozinho não basta como conferência: recurso criado à
# mão, ou de um experimento anterior, não está no estado e sobrevive.
set -euo pipefail

cd "$(dirname "$0")/.."
echo "Isto vai destruir a infraestrutura do projeto."
read -r -p "Digite 'destruir' para confirmar: " confirmacao
[ "$confirmacao" = "destruir" ] || { echo "Cancelado."; exit 1; }

terraform destroy

echo
echo "== O que ainda tem a tag do projeto =="
aws resourcegroupstaggingapi get-resources \
  --tag-filters Key=projeto,Values=tabela-precos \
  --query 'ResourceTagMappingList[].ResourceARN' --output table

echo
echo "== As armadilhas, conferidas uma a uma =="
echo "NAT Gateway (US\$ 32/mês cada):"
aws ec2 describe-nat-gateways --filter Name=state,Values=available \
  --query 'NatGateways[].NatGatewayId' --output text || true
echo "IPs elásticos soltos (US\$ 3,60/mês cada):"
aws ec2 describe-addresses --query 'Addresses[?AssociationId==`null`].PublicIp' --output text || true
echo "Instâncias RDS (o laboratório deveria estar destruído):"
aws rds describe-db-instances --query 'DBInstances[].DBInstanceIdentifier' --output text || true
echo "Grupos de log sem retenção (guardam para sempre):"
aws logs describe-log-groups \
  --query 'logGroups[?retentionInDays==`null`].logGroupName' --output text || true

echo
echo "Se as quatro linhas acima vieram vazias, não sobrou nada cobrando."
