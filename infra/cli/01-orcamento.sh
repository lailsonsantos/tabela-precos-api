#!/usr/bin/env bash
#
# Cria o alerta de orçamento — o primeiro recurso do projeto, sempre.
#
# O Terraform também cria este budget. Existe aqui em CLI de propósito: é o
# único recurso que você quer ter ANTES de rodar qualquer apply, inclusive o
# apply que poderia falhar no meio deixando coisa criada.
#
#   ./01-orcamento.sh voce@exemplo.com [teto-em-dolares]
set -euo pipefail

email="${1:?uso: ./01-orcamento.sh seu-email [teto]}"
teto="${2:-5}"
conta=$(aws sts get-caller-identity --query Account --output text)
nome="tabela-precos-mensal"

# O Budgets é um serviço global: mora em us-east-1 mesmo que o resto não more.
regiao_do_budget="us-east-1"

if aws budgets describe-budget --account-id "$conta" --budget-name "$nome" \
     --region "$regiao_do_budget" >/dev/null 2>&1; then
  echo "Orçamento '$nome' já existe. Nada a fazer."
  exit 0
fi

orcamento=$(cat <<JSON
{
  "BudgetName": "$nome",
  "BudgetLimit": { "Amount": "$teto", "Unit": "USD" },
  "TimeUnit": "MONTHLY",
  "BudgetType": "COST"
}
JSON
)

# Dois avisos, e não um. O de gasto real chega quando o dinheiro já saiu; o de
# projeção chega enquanto ainda dá para desligar alguma coisa.
avisos=$(cat <<JSON
[
  {
    "Notification": {
      "NotificationType": "ACTUAL",
      "ComparisonOperator": "GREATER_THAN",
      "Threshold": 80,
      "ThresholdType": "PERCENTAGE"
    },
    "Subscribers": [{ "SubscriptionType": "EMAIL", "Address": "$email" }]
  },
  {
    "Notification": {
      "NotificationType": "FORECASTED",
      "ComparisonOperator": "GREATER_THAN",
      "Threshold": 100,
      "ThresholdType": "PERCENTAGE"
    },
    "Subscribers": [{ "SubscriptionType": "EMAIL", "Address": "$email" }]
  }
]
JSON
)

aws budgets create-budget \
  --account-id "$conta" \
  --region "$regiao_do_budget" \
  --budget "$orcamento" \
  --notifications-with-subscribers "$avisos"

echo "Orçamento de US\$ $teto criado. Avisos vão para $email."
echo "Confira a caixa de entrada: a AWS manda um e-mail de confirmação."
