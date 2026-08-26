# ---------------------------------------------------------------------------
# A função que lê a planilha
# ---------------------------------------------------------------------------

data "aws_iam_policy_document" "confia_no_lambda" {
  statement {
    actions = ["sts:AssumeRole"]

    principals {
      type        = "Service"
      identifiers = ["lambda.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "importador" {
  name               = "${var.projeto}-importador"
  assume_role_policy = data.aws_iam_policy_document.confia_no_lambda.json
}

data "aws_iam_policy_document" "importador" {
  statement {
    sid       = "GravarLog"
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["${aws_cloudwatch_log_group.importador.arn}:*"]
  }

  statement {
    sid     = "LerAPlanilhaEnviada"
    actions = ["s3:GetObject"]
    # Só o prefixo onde o upload cai, e não o bucket inteiro.
    resources = ["${aws_s3_bucket.uploads.arn}/tabelas/*"]
  }
}

resource "aws_iam_role_policy" "importador" {
  name   = "acesso"
  role   = aws_iam_role.importador.id
  policy = data.aws_iam_policy_document.importador.json
}

# Criado antes da função de propósito: se a Lambda criar o grupo sozinha, ele
# nasce sem retenção e o log fica guardado — e cobrado — para sempre.
resource "aws_cloudwatch_log_group" "importador" {
  name              = "/aws/lambda/${var.projeto}-importador"
  retention_in_days = var.retencao_de_log_em_dias
}

resource "aws_lambda_function" "importador" {
  function_name = "${var.projeto}-importador"
  role          = aws_iam_role.importador.arn
  handler       = "br.com.tabelaprecos.lambda.ImportadorHandler::handleRequest"
  runtime       = "java21"

  # Graviton custa cerca de 20% menos por milissegundo e o parser não usa nada
  # específico de arquitetura.
  architectures = ["arm64"]

  # POI carrega a planilha inteira em memória. Com 512 MB a leitura das 905
  # linhas fica no limite; com 1024 MB roda em metade do tempo, e como a
  # cobrança é por GB-segundo, o dobro de memória pela metade do tempo custa
  # o mesmo.
  memory_size = 1024
  timeout     = 120

  s3_bucket = aws_s3_bucket.artefatos.id
  s3_key    = "importador.zip"

  environment {
    variables = {
      API_URL           = aws_lambda_function_url.api.function_url
      API_EMAIL         = var.importador_email
      API_SENHA         = var.importador_senha
      AWS_REGION_PADRAO = var.regiao
    }
  }

  # O zip precisa existir no bucket antes da função, e o grupo de log
  # antes dela também — senão nasce sem retenção.
  depends_on = [aws_cloudwatch_log_group.importador, aws_s3_object.importador]

  lifecycle {
    # Quem publica código novo é a pipeline; o Terraform cuida da forma da
    # função. Sem isto, todo `apply` desfaria o último deploy.
    ignore_changes = [s3_key, s3_object_version]
  }
}

resource "aws_lambda_permission" "s3_chama_importador" {
  statement_id   = "PermitirInvocacaoDoS3"
  action         = "lambda:InvokeFunction"
  function_name  = aws_lambda_function.importador.function_name
  principal      = "s3.amazonaws.com"
  source_arn     = aws_s3_bucket.uploads.arn
  source_account = data.aws_caller_identity.eu.account_id
}
