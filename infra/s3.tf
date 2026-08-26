data "aws_caller_identity" "eu" {}

locals {
  sufixo = data.aws_caller_identity.eu.account_id
}

# ---------------------------------------------------------------------------
# Onde a planilha cai quando o admin envia
# ---------------------------------------------------------------------------
resource "aws_s3_bucket" "uploads" {
  bucket = "${var.projeto}-uploads-${local.sufixo}"

  # Este é um projeto de estudo: `terraform destroy` precisa funcionar mesmo
  # com arquivo dentro, senão sobra bucket cobrando armazenamento.
  force_destroy = true
}

resource "aws_s3_bucket_public_access_block" "uploads" {
  bucket                  = aws_s3_bucket.uploads.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "uploads" {
  bucket = aws_s3_bucket.uploads.id

  rule {
    apply_server_side_encryption_by_default {
      # AES256 é de graça. KMS cobra por requisição e não acrescenta nada aqui.
      sse_algorithm = "AES256"
    }
  }
}

# Sem esta regra o navegador não consegue enviar nada: o PUT com URL assinada
# é uma requisição de outra origem, e o S3 recusa antes de a assinatura ser
# sequer conferida.
resource "aws_s3_bucket_cors_configuration" "uploads" {
  bucket = aws_s3_bucket.uploads.id

  cors_rule {
    allowed_headers = ["*"]
    allowed_methods = ["PUT"]
    allowed_origins = ["https://${aws_cloudfront_distribution.site.domain_name}"]
    expose_headers  = ["ETag"]
    max_age_seconds = 3000
  }
}

resource "aws_s3_bucket_lifecycle_configuration" "uploads" {
  bucket = aws_s3_bucket.uploads.id

  rule {
    id     = "descartar-upload-interrompido"
    status = "Enabled"

    filter {}

    # Upload que o navegador começou e não terminou continua ocupando espaço
    # e não aparece na listagem. É a cobrança que ninguém encontra.
    abort_incomplete_multipart_upload {
      days_after_initiation = 1
    }
  }

  rule {
    id     = "apagar-planilha-antiga"
    status = "Enabled"

    filter {
      prefix = "tabelas/"
    }

    # O que importa da planilha já está no banco. O arquivo em si só serve
    # para reprocessar, e um mês é tempo de sobra para isso.
    expiration {
      days = 30
    }
  }
}

resource "aws_s3_bucket_notification" "uploads" {
  bucket = aws_s3_bucket.uploads.id

  lambda_function {
    lambda_function_arn = aws_lambda_function.importador.arn
    events              = ["s3:ObjectCreated:*"]
    filter_prefix       = "tabelas/"
    filter_suffix       = ".xlsx"
  }

  depends_on = [aws_lambda_permission.s3_chama_importador]
}

# ---------------------------------------------------------------------------
# Onde ficam os zips das funções
# ---------------------------------------------------------------------------
resource "aws_s3_bucket" "artefatos" {
  bucket        = "${var.projeto}-artefatos-${local.sufixo}"
  force_destroy = true
}

resource "aws_s3_bucket_public_access_block" "artefatos" {
  bucket                  = aws_s3_bucket.artefatos.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_lifecycle_configuration" "artefatos" {
  bucket = aws_s3_bucket.artefatos.id

  rule {
    id     = "descartar-versao-antiga"
    status = "Enabled"

    filter {}

    # Zip de 64 MB a cada deploy vira dinheiro parado em poucos meses.
    expiration {
      days = 14
    }

    abort_incomplete_multipart_upload {
      days_after_initiation = 1
    }
  }
}

# ---------------------------------------------------------------------------
# Onde mora o site
# ---------------------------------------------------------------------------
resource "aws_s3_bucket" "site" {
  bucket        = "${var.projeto}-site-${local.sufixo}"
  force_destroy = true
}

resource "aws_s3_bucket_public_access_block" "site" {
  bucket                  = aws_s3_bucket.site.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

# O bucket não é público: só o CloudFront lê, e só esta distribuição.
resource "aws_s3_bucket_policy" "site" {
  bucket = aws_s3_bucket.site.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "SomenteEstaDistribuicao"
      Effect    = "Allow"
      Principal = { Service = "cloudfront.amazonaws.com" }
      Action    = "s3:GetObject"
      Resource  = "${aws_s3_bucket.site.arn}/*"
      Condition = {
        StringEquals = {
          "AWS:SourceArn" = aws_cloudfront_distribution.site.arn
        }
      }
    }]
  })
}
