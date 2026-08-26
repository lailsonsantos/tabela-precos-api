# tabela-precos-api

Spring Boot, Java 21. Guarda as regras de negócio do catálogo: o histórico de
preços, os parâmetros comerciais e a autenticação do administrador.

Faz parte de um projeto de três repositórios:

| Repositório                                                                          | O que é                            |
|--------------------------------------------------------------------------------------|------------------------------------|
| [tabela-precos-importador](https://github.com/lailsonsantos/tabela-precos-importador) | parser Java + Lambda Kotlin        |
| [tabela-precos-api](https://github.com/lailsonsantos/tabela-precos-api)               | este — Spring Boot, Java 21        |
| [tabela-precos-web](https://github.com/lailsonsantos/tabela-precos-web)               | React + Vite                       |

O plano completo está
[aqui](https://claude.ai/code/artifact/e09aab9f-49c6-4f8d-8192-8d5410a8fc24).

## Rodar

```bash
docker compose up -d
JWT_SEGREDO=$(openssl rand -hex 32) ADMIN_EMAIL=voce@exemplo.com ADMIN_SENHA=troque-isso ./gradlew bootRun
```

Os testes não precisam do compose: o Testcontainers sobe um Postgres próprio e
descartável.

```bash
./gradlew test
```

## Rotas

| Rota                              | Acesso    | O que faz                                             |
|-----------------------------------|-----------|-------------------------------------------------------|
| `POST /auth/login`                | público   | Troca e-mail e senha por um token de 8 horas          |
| `GET /catalogo`                   | público   | A vitrine, com busca, filtro e paginação              |
| `GET /catalogo/{sku}/historico`   | público   | A linha do tempo de preço de um produto               |
| `POST /admin/importacoes`         | token     | Recebe a tabela do dia já lida pelo importador        |
| `GET /admin/importacoes`          | token     | O que já entrou                                       |
| `GET /admin/parametros`           | token     | Juros, taxa de cartão e desconto por escopo           |
| `PUT /admin/parametros/{escopo}`  | token     | Ajusta o escopo; `GLOBAL` vale para tudo              |

Rota que ninguém liberou explicitamente nasce negada.

## Três decisões que valem explicação

**A API não abre Excel.** Quem lê a planilha é o
[importador](https://github.com/lailsonsantos/tabela-precos-importador). Aqui
chega o resultado da leitura, já interpretado e com o preço base calculado.

**A vitrine não devolve a descrição crua.** A linha original do fornecedor
termina com o custo em dólar (`/UNI 121.00`), então o público vê
`nome_exibicao`, montado dos campos já interpretados. Um teste falha se
`custo`, `markup` ou `descricaoRaw` aparecerem no JSON público.

**Reimportar o mesmo dia corrige, não duplica.** A chave de `preco_diario` é
produto mais data. Subir o arquivo duas vezes por engano não estraga o
histórico.

## Configuração

| Variável              | Obrigatória | Para quê                                        |
|-----------------------|-------------|--------------------------------------------------|
| `JWT_SEGREDO`         | sim         | Assina o token; mínimo de 32 caracteres          |
| `ADMIN_EMAIL`         | primeira subida | Cria o primeiro administrador                |
| `ADMIN_SENHA`         | primeira subida | Senha dele, guardada em BCrypt               |
| `DB_URL`, `DB_USUARIO`, `DB_SENHA` | não | Padrão aponta para o compose local, na porta 5433 |
| `DB_PORTA`            | não         | Porta que o compose publica; padrão 5433         |
| `JWT_VALIDADE_MINUTOS`| não         | Padrão 480                                       |

`JWT_SEGREDO` não tem valor padrão de propósito: este repositório é público, e
segredo com padrão é segredo que chega em produção sem ninguém notar. A
aplicação se recusa a subir sem ele.

## Se os testes reclamarem de Docker

O erro "Could not find a valid Docker environment" com Docker 29 ou mais novo
não é falta de Docker: é o cliente que o Testcontainers embute negociando a API
1.32, que o daemon recusa desde a 1.40. O build já força a 1.44; para
sobrescrever, exporte `DOCKER_API_VERSION`.
