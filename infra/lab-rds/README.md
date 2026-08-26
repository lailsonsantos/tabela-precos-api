# Laboratório de RDS

Estado separado do resto de propósito. O banco de produção é o Neon, no plano
gratuito; isto aqui existe para você aprender RDS, VPC e grupo de segurança
num sábado e **destruir no domingo**.

```bash
terraform init
terraform apply     # ~US$ 0,02 por hora ligado
# ... estude ...
terraform destroy   # não esqueça
```

Deixar ligado um mês inteiro custaria cerca de US$ 14, que é quase três vezes
o orçamento de alerta do projeto.

## Por que este banco é público

Um RDS em subrede privada precisaria de NAT Gateway para alcançar a internet,
e o NAT custa US$ 32 por mês — mais que o próprio banco. Aqui a instância fica
na subrede padrão com IP público e o grupo de segurança libera **só o seu IP**
na porta 5432. Para um laboratório que vive um fim de semana, isso troca
US$ 32 por uma regra de firewall de uma linha.

Em produção de verdade a conta é outra e a resposta seria a subrede privada.

## `destroy`, não `stop`

Instância parada continua cobrando armazenamento, e a AWS religa sozinha
depois de sete dias. O que economiza é destruir.
