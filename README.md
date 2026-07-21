# Movidesk Webhook SQL Final

Sistema Java/Spring Boot para:

- consultar tickets reais no Movidesk via token;
- filtrar somente:
  - tickets da Qualidade em teste;
  - tickets do Desenvolvimento em desenvolvimento;
- salvar os tickets filtrados em banco SQL;
- gerar TXT no padrão:

```text
TICKET | TITULO | TECNICO_RESPONSAVEL

123456 | Erro no PDV ao finalizar venda | João Silva
```

## Filtro aplicado

### Qualidade

```text
ownerTeam = Qualidade
status = Controle de Qualidade
justification contém "em teste"
```

### Desenvolvimento

```text
ownerTeam = Desenvolvimento
status = Desenvolvimento
```

## Como rodar

1. Abra `src/main/resources/application.properties`.
2. Coloque o token em:

```properties
app.movidesk.token=COLE_SEU_TOKEN_AQUI
```

3. Rode pela IDE ou pelo terminal:

```bash
mvn spring-boot:run
```

4. Teste se está online:

```text
GET http://localhost:8084/webhooks/movidesk/health
```

5. Exporte:

```text
POST http://localhost:8084/webhooks/movidesk/exportar
```

No Postman, use `Body: none`.

## Ver resultado

TXT:

```text
data/tickets_movidesk_reais.txt
```

Banco:

```text
GET http://localhost:8084/tickets-db
GET http://localhost:8084/tickets-db/qualidade
GET http://localhost:8084/tickets-db/desenvolvimento
```

Console H2:

```text
http://localhost:8084/h2-console
```

Configuração H2:

```text
JDBC URL: jdbc:h2:file:./data/movidesk-db
User Name: sa
Password: deixe vazio
```

## Segurança

Este sistema consulta o Movidesk usando apenas GET. Ele não altera, não apaga, não comenta e não finaliza tickets.
