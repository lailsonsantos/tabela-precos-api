terraform {
  required_version = ">= 1.9"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }

  # Estado local por padrão. Para guardar remoto, crie o bucket antes e
  # descomente — o bucket do estado não pode ser criado pelo próprio estado:
  #
  #   aws s3 mb s3://tabela-precos-estado
  #   aws s3api put-bucket-versioning --bucket tabela-precos-estado \
  #     --versioning-configuration Status=Enabled
  #
  # backend "s3" {
  #   bucket       = "tabela-precos-estado"
  #   key          = "producao.tfstate"
  #   region       = "us-east-1"
  #   encrypt      = true
  #   use_lockfile = true
  # }
}

provider "aws" {
  region = var.regiao

  # Toda cobrança fica rastreável por projeto no Cost Explorer. Sem isso,
  # descobrir quem gastou exige adivinhar pelo nome do recurso.
  default_tags {
    tags = {
      projeto   = var.projeto
      ambiente  = "producao"
      terraform = "true"
    }
  }
}
