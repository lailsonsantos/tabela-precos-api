# ---------------------------------------------------------------------------
# O código inicial das funções
# ---------------------------------------------------------------------------
# A função Lambda aponta para um objeto no S3, e a AWS recusa criar a função se
# o objeto não existir. Como o bucket nasce neste mesmo apply, não há como
# enviar o zip antes — o primeiro apply falharia no meio, com o bucket criado
# e as funções não.
#
# Estes dois recursos resolvem a ordem: o Terraform envia o zip que já está
# construído na máquina e só então cria a função. Depois disso quem publica é
# a pipeline, e o `ignore_changes` evita que o próximo apply desfaça o deploy.

variable "pacote_api" {
  description = "Zip da API. Rode ./gradlew build antes do primeiro apply"
  type        = string
  default     = "../build/distributions/api.zip"
}

variable "pacote_importador" {
  description = "Zip do importador; assume os três repositórios lado a lado"
  type        = string
  default     = "../../tabela-precos-importador/lambda/build/distributions/importador.zip"
}

resource "aws_s3_object" "api" {
  bucket = aws_s3_bucket.artefatos.id
  key    = "api.zip"
  source = var.pacote_api

  # O etag entra para o Terraform perceber que o arquivo local mudou. Fica em
  # ignore_changes junto com o source porque, depois do primeiro apply, quem
  # manda versão nova é a pipeline.
  etag = filemd5(var.pacote_api)

  lifecycle {
    ignore_changes = [etag, source]
  }
}

resource "aws_s3_object" "importador" {
  bucket = aws_s3_bucket.artefatos.id
  key    = "importador.zip"
  source = var.pacote_importador
  etag   = filemd5(var.pacote_importador)

  lifecycle {
    ignore_changes = [etag, source]
  }
}
