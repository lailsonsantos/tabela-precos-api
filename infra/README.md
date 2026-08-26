# Infraestrutura

Todo o Terraform do projeto mora aqui, e não espalhado pelos três
repositórios: as peças se referenciam entre si — o CORS do bucket precisa do
domínio do CloudFront, a variável de ambiente da API precisa do nome do
bucket — e dividir isso em três estados obrigaria a inventar um jeito de um
ler a saída do outro. Cada repositório publica o seu artefato; quem cria os
recursos é este diretório.

## Pela linha de comando

Os verbos do dia a dia — publicar, conferir, medir custo, desligar — estão em
[`cli/`](cli/), com um README explicando quando usar CLI e quando usar
Terraform. Comece por `cli/00-verificar.sh`.

## A ordem importa

```bash
cp terraform.tfvars.exemplo terraform.tfvars   # e preencha

# Os zips precisam existir antes: o Terraform os envia ao bucket e só então
# cria as funções, porque a AWS recusa criar função apontando para objeto que
# não existe.
(cd .. && ./gradlew build -x test)
(cd ../../tabela-precos-importador && ./gradlew :lambda:build -x test)

terraform init
terraform apply -target=aws_budgets_budget.mensal   # primeiro o alarme
terraform apply
```

O orçamento vai primeiro de propósito. Um erro de configuração na AWS não
avisa: ele aparece na fatura do mês seguinte.

Depois do `apply`, ligue as pipelines:

```bash
terraform output papeis_de_deploy
gh variable set AWS_HABILITADO --body true --repo lailsonsantos/tabela-precos-api
gh secret set AWS_ROLE_ARN --body "<papel da api>" --repo lailsonsantos/tabela-precos-api
gh secret set BUCKET_ARTEFATOS --body "$(terraform output -raw bucket_de_artefatos)" \
  --repo lailsonsantos/tabela-precos-api
```

E o equivalente nos outros dois — o repositório da web usa `AWS_ROLE_ARN`,
`BUCKET_SITE`, `CLOUDFRONT_ID` e `API_URL`.

## O que isto custa

| Recurso                | Custo/mês | Por quê                                          |
|------------------------|-----------|--------------------------------------------------|
| Lambda (API + importador) | US$ 0  | O free tier de Lambda **não expira**: 1 milhão de requisições e 400 mil GB-segundos por mês, para sempre |
| CloudFront             | US$ 0     | 1 TB de saída e 10 milhões de requisições sempre gratuitos |
| S3                     | ~US$ 0,10 | Três buckets pequenos, com ciclo de vida apagando o que envelhece |
| CloudWatch Logs        | ~US$ 0,05 | Retenção de 7 dias em todo grupo                  |
| Budget, IAM, OIDC      | US$ 0     | Não cobram                                        |
| Banco                  | US$ 0     | Neon, plano gratuito                              |

**O que não está aqui, e é o motivo de a conta caber:** nenhum NAT Gateway
(US$ 32/mês), nenhum IP público fixo (US$ 3,60/mês por IP), nenhum RDS
(~US$ 14/mês), nenhuma zona no Route 53 (US$ 0,50/mês), nenhum contêiner
sempre ligado (US$ 25/mês para cima).

A Lambda fica **fora da VPC**, e é justamente isso que dispensa o NAT. Ela
fala com o banco pela internet, e com a API por HTTP.

## Decisões que valem explicação

**SnapStart na API, e por isso x86_64.** Um Spring Boot leva perto de dez
segundos para responder a primeira chamada. O SnapStart tira um retrato da JVM
já inicializada e corta isso para um a dois segundos — mas não funciona em
Graviton. O importador, que ninguém espera, roda em arm64 e custa 20% menos.

**Nada de chave de acesso no GitHub.** Chave permanente guardada como segredo
é o vazamento mais comum de credencial da AWS: ela não expira e serve a quem a
encontrar. Com OIDC, o GitHub apresenta um token de vida curta e a condição no
papel exige repositório e branch exatos.

**`ignore_changes` no código das funções.** Quem publica código é a pipeline;
o Terraform cuida da forma. Sem isso, todo `apply` desfaria o último deploy.

**Grupos de log criados antes das funções.** Se a Lambda criar o grupo
sozinha, ele nasce sem retenção — e log sem retenção fica guardado, e cobrado,
para sempre.

## O laboratório de RDS

O banco de produção é o Neon, gratuito. Para estudar RDS de verdade existe
`lab-rds/`, com estado separado: você aplica no sábado, estuda e destrói no
domingo. Ligado o mês inteiro custaria cerca de US$ 14, quase três vezes o
orçamento de alerta.

## Desligar tudo

```bash
terraform destroy
```

Os buckets têm `force_destroy` porque isto é um projeto de estudo: um destroy
que falha por causa de arquivo dentro do bucket deixa recurso cobrando.
