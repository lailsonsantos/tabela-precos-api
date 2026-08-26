variable "projeto" {
  description = "Prefixo de todo recurso e valor da tag projeto"
  type        = string
  default     = "tabela-precos"
}

variable "regiao" {
  description = "Região da AWS. us-east-1 é a mais barata e a que recebe novidades primeiro"
  type        = string
  default     = "us-east-1"
}

variable "email_alerta" {
  description = "Para onde vai o aviso de orçamento estourado"
  type        = string
}

variable "orcamento_mensal_usd" {
  description = "Teto de gasto mensal. O alerta é o que separa um erro de configuração de uma fatura ruim"
  type        = number
  default     = 5
}

variable "github_dono" {
  description = "Dono dos repositórios no GitHub"
  type        = string
  default     = "lailsonsantos"
}

variable "banco_url" {
  description = "JDBC do Postgres — o plano usa o Neon, que tem plano gratuito"
  type        = string
  sensitive   = true
}

variable "banco_usuario" {
  type      = string
  sensitive = true
}

variable "banco_senha" {
  type      = string
  sensitive = true
}

variable "jwt_segredo" {
  description = "Mínimo de 32 caracteres. Gere com: openssl rand -hex 32"
  type        = string
  sensitive   = true

  validation {
    condition     = length(var.jwt_segredo) >= 32
    error_message = "O segredo do JWT precisa de pelo menos 32 caracteres."
  }
}

variable "importador_email" {
  description = "Administrador de serviço que o importador usa para falar com a API"
  type        = string
  sensitive   = true
}

variable "importador_senha" {
  type      = string
  sensitive = true
}

variable "retencao_de_log_em_dias" {
  description = "Log sem retenção definida fica guardado para sempre, e cobrado para sempre"
  type        = number
  default     = 7
}
