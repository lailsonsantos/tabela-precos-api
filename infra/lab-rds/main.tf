terraform {
  required_version = ">= 1.9"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
    http = {
      source  = "hashicorp/http"
      version = "~> 3.4"
    }
  }
}

provider "aws" {
  region = var.regiao

  default_tags {
    tags = {
      projeto   = "tabela-precos"
      ambiente  = "laboratorio"
      terraform = "true"
      efemero   = "sim"
    }
  }
}

variable "regiao" {
  type    = string
  default = "us-east-1"
}

variable "senha_do_banco" {
  description = "Mínimo de 8 caracteres. Isto é um laboratório: não reaproveite senha de nada"
  type        = string
  sensitive   = true
}

# Descobre o IP de saída da sua máquina para o grupo de segurança liberar só
# ele. Trocar de rede quebra o acesso — e é para quebrar mesmo.
data "http" "meu_ip" {
  url = "https://checkip.amazonaws.com"
}

data "aws_vpc" "padrao" {
  default = true
}

locals {
  meu_ip = "${chomp(data.http.meu_ip.response_body)}/32"
}

resource "aws_security_group" "banco" {
  name        = "tabela-precos-lab-banco"
  description = "Postgres do laboratorio, so para o IP de quem aplicou"
  vpc_id      = data.aws_vpc.padrao.id

  ingress {
    description = "Postgres a partir da maquina de quem aplicou"
    from_port   = 5432
    to_port     = 5432
    protocol    = "tcp"
    cidr_blocks = [local.meu_ip]
  }
}

resource "aws_db_instance" "lab" {
  identifier     = "tabela-precos-lab"
  engine         = "postgres"
  engine_version = "16"

  # A menor que existe com Graviton. Cerca de US$ 0,016 por hora.
  instance_class = "db.t4g.micro"

  allocated_storage = 20
  storage_type      = "gp3"
  storage_encrypted = true

  db_name  = "tabela_precos"
  username = "tabela"
  password = var.senha_do_banco

  vpc_security_group_ids = [aws_security_group.banco.id]
  publicly_accessible    = true

  # Laboratório: nada de retenção, nada de snapshot final, nada que sobreviva
  # ao destroy cobrando armazenamento sem ninguém lembrar.
  backup_retention_period = 0
  skip_final_snapshot     = true
  deletion_protection     = false

  # Sem isto, a AWS aumenta o disco sozinha e a cobrança sobe em silêncio.
  max_allocated_storage = 0

  apply_immediately = true
}

output "url_jdbc" {
  description = "Vai em DB_URL"
  value       = "jdbc:postgresql://${aws_db_instance.lab.endpoint}/tabela_precos"
}

output "lembrete" {
  value = "Rode 'terraform destroy' quando terminar. Parar nao adianta: a AWS religa em 7 dias e o disco continua cobrando."
}
