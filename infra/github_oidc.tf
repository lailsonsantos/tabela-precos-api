# ---------------------------------------------------------------------------
# A pipeline entra sem chave permanente
# ---------------------------------------------------------------------------
# Chave de acesso guardada como segredo do GitHub é o vazamento mais comum de
# credencial da AWS: ela não expira e serve a quem a encontrar. Com OIDC, o
# GitHub apresenta um token de vida curta e a AWS decide se aquele repositório
# e aquele branch merecem o papel.

resource "aws_iam_openid_connect_provider" "github" {
  url             = "https://token.actions.githubusercontent.com"
  client_id_list  = ["sts.amazonaws.com"]
  thumbprint_list = ["6938fd4d98bab03faadb97b34396831e3780aea1"]
}

locals {
  repositorios = {
    api        = "tabela-precos-api"
    importador = "tabela-precos-importador"
    web        = "tabela-precos-web"
  }
}

data "aws_iam_policy_document" "confia_no_github" {
  for_each = local.repositorios

  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]

    principals {
      type        = "Federated"
      identifiers = [aws_iam_openid_connect_provider.github.arn]
    }

    condition {
      test     = "StringEquals"
      variable = "token.actions.githubusercontent.com:aud"
      values   = ["sts.amazonaws.com"]
    }

    # Só o branch principal daquele repositório. Sem esta condição, qualquer
    # repositório do GitHub poderia assumir o papel.
    condition {
      test     = "StringEquals"
      variable = "token.actions.githubusercontent.com:sub"
      values   = ["repo:${var.github_dono}/${each.value}:ref:refs/heads/main"]
    }
  }
}

resource "aws_iam_role" "deploy" {
  for_each = local.repositorios

  name               = "${var.projeto}-deploy-${each.key}"
  assume_role_policy = data.aws_iam_policy_document.confia_no_github[each.key].json
}

# Cada pipeline recebe só o que precisa para publicar a sua parte.

data "aws_iam_policy_document" "deploy_api" {
  statement {
    actions   = ["s3:PutObject"]
    resources = ["${aws_s3_bucket.artefatos.arn}/api.zip"]
  }

  statement {
    actions = [
      "lambda:UpdateFunctionCode",
      "lambda:PublishVersion",
      "lambda:UpdateAlias",
      "lambda:GetFunction",
      "lambda:GetFunctionConfiguration",
    ]
    resources = [aws_lambda_function.api.arn]
  }
}

data "aws_iam_policy_document" "deploy_importador" {
  statement {
    actions   = ["s3:PutObject"]
    resources = ["${aws_s3_bucket.artefatos.arn}/importador.zip"]
  }

  statement {
    actions = [
      "lambda:UpdateFunctionCode",
      "lambda:GetFunction",
      "lambda:GetFunctionConfiguration",
    ]
    resources = [aws_lambda_function.importador.arn]
  }
}

data "aws_iam_policy_document" "deploy_web" {
  statement {
    actions   = ["s3:PutObject", "s3:DeleteObject", "s3:ListBucket"]
    resources = [aws_s3_bucket.site.arn, "${aws_s3_bucket.site.arn}/*"]
  }

  statement {
    actions   = ["cloudfront:CreateInvalidation"]
    resources = [aws_cloudfront_distribution.site.arn]
  }
}

resource "aws_iam_role_policy" "deploy" {
  for_each = {
    api        = data.aws_iam_policy_document.deploy_api.json
    importador = data.aws_iam_policy_document.deploy_importador.json
    web        = data.aws_iam_policy_document.deploy_web.json
  }

  name   = "publicar"
  role   = aws_iam_role.deploy[each.key].id
  policy = each.value
}
