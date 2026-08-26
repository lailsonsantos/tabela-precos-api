# Isto vem antes de qualquer outro recurso de propósito. Um erro de
# configuração na AWS não avisa: ele aparece na fatura do mês seguinte.

resource "aws_budgets_budget" "mensal" {
  name         = "${var.projeto}-mensal"
  budget_type  = "COST"
  limit_amount = var.orcamento_mensal_usd
  limit_unit   = "USD"
  time_unit    = "MONTHLY"

  # Aviso quando já gastou 80% do teto.
  notification {
    comparison_operator        = "GREATER_THAN"
    threshold                  = 80
    threshold_type             = "PERCENTAGE"
    notification_type          = "ACTUAL"
    subscriber_email_addresses = [var.email_alerta]
  }

  # E quando a projeção do mês passa de 100%, que chega antes do estrago.
  notification {
    comparison_operator        = "GREATER_THAN"
    threshold                  = 100
    threshold_type             = "PERCENTAGE"
    notification_type          = "FORECASTED"
    subscriber_email_addresses = [var.email_alerta]
  }
}
