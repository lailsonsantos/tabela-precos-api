# tabela-precos-api

Spring Boot, Java 21. Guarda as regras de negócio do catálogo: parâmetros
comerciais, autenticação do admin e as consultas que a web faz.

Faz parte de um projeto de três repositórios:

| Repositório                                                                          | O que é                            |
|--------------------------------------------------------------------------------------|------------------------------------|
| [tabela-precos-importador](https://github.com/lailsonsantos/tabela-precos-importador) | parser Java + Lambda Kotlin        |
| [tabela-precos-api](https://github.com/lailsonsantos/tabela-precos-api)               | este — Spring Boot, Java 21        |
| [tabela-precos-web](https://github.com/lailsonsantos/tabela-precos-web)               | React + Vite                       |

O plano completo está
[aqui](https://claude.ai/code/artifact/e09aab9f-49c6-4f8d-8192-8d5410a8fc24).
Esta API é a fase 3.

## O que vai existir aqui

- `GET /catalogo` — público. Devolve DTO **sem custo e sem markup**: a página
  que o cliente vê nunca pode expor a margem.
- `GET /produtos/{id}/historico` — a variação de preço, que é o motivo de
  guardar um retrato por dia.
- `PUT /admin/parametros` — juros, taxa de cartão e desconto, que não existem
  na planilha e nascem aqui.
- `POST /admin/uploads` — devolve a URL assinada para o navegador mandar o
  `.xlsx` direto ao S3. A API não abre Excel; quem lê o arquivo é o
  [importador](https://github.com/lailsonsantos/tabela-precos-importador).

## Divisão do cálculo

O importador grava `preco_base_brl` já resolvido: custo × cotação, mais markup,
mais frete. Esta API aplica só o que muda sem reimportar nada — juros, taxa e
desconto — na hora da leitura. Assim mudar o desconto de hoje não reescreve o
histórico de ontem.
