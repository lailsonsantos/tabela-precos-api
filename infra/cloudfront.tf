resource "aws_cloudfront_origin_access_control" "site" {
  name                              = "${var.projeto}-site"
  origin_access_control_origin_type = "s3"
  signing_behavior                  = "always"
  signing_protocol                  = "sigv4"
}

resource "aws_cloudfront_distribution" "site" {
  enabled             = true
  default_root_object = "index.html"
  comment             = "Catálogo público do ${var.projeto}"

  # PriceClass_100 deixa de fora os pontos da América do Sul, então o Brasil é
  # servido dos Estados Unidos. Com 1 TB por mês sempre gratuito, a diferença
  # de preço é zero e a de latência é de dezenas de milissegundos num catálogo
  # estático. Trocar para PriceClass_All se isso algum dia incomodar.
  price_class = "PriceClass_100"

  origin {
    domain_name              = aws_s3_bucket.site.bucket_regional_domain_name
    origin_id                = "site"
    origin_access_control_id = aws_cloudfront_origin_access_control.site.id
  }

  default_cache_behavior {
    target_origin_id       = "site"
    viewer_protocol_policy = "redirect-to-https"
    allowed_methods        = ["GET", "HEAD", "OPTIONS"]
    cached_methods         = ["GET", "HEAD"]
    compress               = true

    # Políticas gerenciadas da AWS: CachingOptimized.
    cache_policy_id = "658327ea-f89d-4fab-a63d-7e88639e58f6"
  }

  # A aplicação é de página única: qualquer caminho tem de devolver o
  # index.html, senão abrir /admin direto no navegador dá 403 do S3.
  dynamic "custom_error_response" {
    for_each = [403, 404]

    content {
      error_code            = custom_error_response.value
      response_code         = 200
      response_page_path    = "/index.html"
      error_caching_min_ttl = 10
    }
  }

  restrictions {
    geo_restriction {
      restriction_type = "none"
    }
  }

  viewer_certificate {
    # Certificado do domínio do próprio CloudFront. Domínio próprio exigiria
    # uma zona no Route 53, que custa US$ 0,50 por mês para nada durante o
    # estudo.
    cloudfront_default_certificate = true
  }
}
