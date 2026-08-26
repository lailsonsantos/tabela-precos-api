output "endereco_do_site" {
  description = "Endereço público do catálogo"
  value       = "https://${aws_cloudfront_distribution.site.domain_name}"
}

output "endereco_da_api" {
  description = "Vai em VITE_API_URL na hora de construir o front"
  value       = aws_lambda_function_url.api.function_url
}

output "bucket_de_uploads" {
  value = aws_s3_bucket.uploads.id
}

output "bucket_do_site" {
  value = aws_s3_bucket.site.id
}

output "bucket_de_artefatos" {
  value = aws_s3_bucket.artefatos.id
}

output "distribuicao_cloudfront" {
  value = aws_cloudfront_distribution.site.id
}

output "papeis_de_deploy" {
  description = "Vão nos segredos AWS_ROLE_ARN de cada repositório"
  value       = { for nome, papel in aws_iam_role.deploy : nome => papel.arn }
}
