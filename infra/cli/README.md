# AWS pela linha de comando

Sete scripts, na ordem em que se usam. Cada um é curto de propósito: dá para
ler antes de rodar.

```bash
./00-verificar.sh                      # antes de tudo
./01-orcamento.sh voce@exemplo.com     # o alarme vem primeiro
cd .. && terraform apply               # os recursos
cli/03-ligar-pipelines.sh              # segredos no GitHub
cli/04-publicar-na-mao.sh tudo         # primeiro deploy
cli/05-conferir-no-ar.sh               # está de pé?
cli/02-quanto-gastei.sh                # ao fim de cada sessão
cli/06-desligar.sh                     # quando terminar
```

## Por que CLI e Terraform juntos

A pergunta aparece em entrevista, e a resposta curta é: eles resolvem coisas
diferentes.

**Terraform descreve o que deve existir.** Ele guarda um estado, compara com a
realidade e conserta a diferença. É o certo para a forma da infraestrutura —
bucket, função, papel, política — porque você quer poder olhar um arquivo e
saber o que existe, e poder destruir tudo com um comando.

**A CLI executa uma ação agora.** Não guarda estado nem tenta convergir nada.
É o certo para verbos: publicar código, invalidar cache, ler log, consultar
custo, conferir se está de pé.

A regra prática deste projeto: **substantivo é Terraform, verbo é CLI.** Um
bucket é substantivo. Copiar um arquivo para ele é verbo.

Duas exceções deliberadas:

- O **orçamento** existe nos dois. Em CLI porque você quer o alarme ligado
  antes do primeiro `apply` — inclusive antes de um apply que falhe no meio
  deixando recurso criado. O Terraform o recria e depois assume; `create-budget`
  não falha se já existe, e o script confere antes.
- O **deploy manual** (`04`) faz o que a pipeline faria. Existe para o primeiro
  deploy, quando o GitHub ainda não tem os segredos, e para quando a pipeline
  estiver fora do ar.

## Detalhes que valem saber

**`aws login` guarda token de vida curta**, diferente de `aws configure`, que
grava uma access key permanente em `~/.aws/credentials`. Chave permanente é o
vazamento mais comum de credencial da AWS: ela não expira e serve a quem a
encontrar. Se puder escolher, escolha o login.

**O Budgets é um serviço global** e mora em `us-east-1` mesmo que o resto do
projeto não more. Chamar `create-budget` apontando para outra região falha com
uma mensagem que não ajuda em nada.

**O Cost Explorer cobra US$ 0,01 por chamada.** É barato e não é de graça:
`02-quanto-gastei.sh` faz duas chamadas por execução, e por isso não está num
laço nem num cron de cinco minutos.

**`aws lambda wait published-version-active` existe por causa do SnapStart.**
Publicar a versão e apontar o apelido na sequência serviria requisição para
uma versão cujo retrato da JVM ainda está sendo tirado.

**`06-desligar.sh` confere quatro coisas depois do destroy** — NAT Gateway, IP
elástico solto, instância RDS e grupo de log sem retenção. Nenhuma delas
aparece no estado do Terraform se tiver sido criada à mão, e são exatamente as
que cobram em silêncio.
