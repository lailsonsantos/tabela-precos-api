# ---------------------------------------------------------------------------
# A API, que roda como função em vez de contêiner sempre ligado
# ---------------------------------------------------------------------------

resource "aws_iam_role" "api" {
  name               = "${var.projeto}-api"
  assume_role_policy = data.aws_iam_policy_document.confia_no_lambda.json
}

data "aws_iam_policy_document" "api" {
  statement {
    sid       = "GravarLog"
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["${aws_cloudwatch_log_group.api.arn}:*"]
  }

  statement {
    sid     = "AssinarUploadDaPlanilha"
    actions = ["s3:PutObject"]
    # A URL assinada carrega a permissão de quem assinou: sem isto aqui, o
    # navegador recebe uma URL bem formada que o S3 recusa.
    resources = ["${aws_s3_bucket.uploads.arn}/tabelas/*"]
  }
}

resource "aws_iam_role_policy" "api" {
  name   = "acesso"
  role   = aws_iam_role.api.id
  policy = data.aws_iam_policy_document.api.json
}

resource "aws_cloudwatch_log_group" "api" {
  name              = "/aws/lambda/${var.projeto}-api"
  retention_in_days = var.retencao_de_log_em_dias
}

resource "aws_lambda_function" "api" {
  function_name = "${var.projeto}-api"
  role          = aws_iam_role.api.arn
  handler       = "br.com.tabelaprecos.api.lambda.ManipuladorLambda"
  runtime       = "java21"

  # x86_64 e não arm64: o SnapStart não funciona em Graviton, e sem ele a
  # primeira chamada de um Spring Boot leva perto de dez segundos.
  architectures = ["x86_64"]

  memory_size = 1024
  timeout     = 30

  s3_bucket = aws_s3_bucket.artefatos.id
  s3_key    = "api.zip"

  # Publica versão a cada mudança, que é o que o SnapStart precisa para tirar
  # o retrato da JVM já inicializada.
  publish = true

  snap_start {
    apply_on = "PublishedVersions"
  }

  environment {
    variables = {
      DB_URL       = var.banco_url
      DB_USUARIO   = var.banco_usuario
      DB_SENHA     = var.banco_senha
      JWT_SEGREDO  = var.jwt_segredo
      S3_BUCKET    = aws_s3_bucket.uploads.id
      CORS_ORIGENS = "https://${aws_cloudfront_distribution.site.domain_name}"
    }
  }

  # O zip precisa existir no bucket antes da função, e o grupo de log
  # antes dela também — senão nasce sem retenção.
  depends_on = [aws_cloudwatch_log_group.api, aws_s3_object.api]

  lifecycle {
    ignore_changes = [s3_key, s3_object_version]
  }
}

resource "aws_lambda_alias" "api" {
  name             = "producao"
  function_name    = aws_lambda_function.api.function_name
  function_version = aws_lambda_function.api.version
}

resource "aws_lambda_function_url" "api" {
  function_name = aws_lambda_function.api.function_name
  qualifier     = aws_lambda_alias.api.name

  # A autenticação é do próprio Spring Security, com o token que a API emite.
  # AWS_IAM aqui exigiria assinar cada requisição do navegador.
  authorization_type = "NONE"

  cors {
    allow_origins = ["https://${aws_cloudfront_distribution.site.domain_name}"]
    allow_methods = ["GET", "POST", "PUT", "OPTIONS"]
    allow_headers = ["authorization", "content-type"]
    max_age       = 3600
  }
}
