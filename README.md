# Movidesk Ticket Exporter

Sistema desenvolvido em **Java + Spring Boot** para integração com a API do Movidesk.

O projeto realiza consultas de tickets, aplica filtros específicos, salva os dados em banco SQL e gera arquivos TXT com os chamados encontrados.

## Tecnologias utilizadas

* Java
* Spring Boot
* Spring Data JPA
* H2 Database
* Maven
* API REST
* Postman

## Funcionalidades

* Consultar tickets reais do Movidesk utilizando token de acesso;
* Filtrar tickets específicos por equipe e status;
* Salvar os tickets filtrados em banco SQL;
* Gerar arquivo TXT no formato:

```text
TICKET | TITULO | TECNICO_RESPONSAVEL

123456 | Erro no PDV ao finalizar venda | João Silva
```

## Filtros aplicados

### Qualidade

São considerados tickets da Qualidade quando:

```text
ownerTeam = Qualidade
status = Controle de Qualidade
justification contém "em teste"
```

### Desenvolvimento

São considerados tickets do Desenvolvimento quando:

```text
ownerTeam = Desenvolvimento
status = Desenvolvimento
```

## Como executar

### 1. Configurar o token do Movidesk

Abra o arquivo:

```text
src/main/resources/application.properties
```

Informe o token:

```properties
app.movidesk.token=COLE_SEU_TOKEN_AQUI
```

### 2. Executar a aplicação

Pela IDE ou pelo terminal:

```bash
mvn spring-boot:run
```

A aplicação será iniciada na porta:

```text
8084
```

## Testando a aplicação

### Verificar se está online

```http
GET http://localhost:8084/webhooks/movidesk/health
```

### Exportar tickets

```http
POST http://localhost:8084/webhooks/movidesk/exportar
```

No Postman, utilize:

```text
Body: none
```

## Consultando resultados

### Arquivo TXT gerado

Após a exportação, o arquivo será criado em:

```text
data/tickets_movidesk_reais.txt
```

Exemplo:

```text
123456 | Erro no PDV ao finalizar venda | João Silva
```

### Consultas via API

Todos os tickets salvos:

```http
GET http://localhost:8084/tickets-db
```

Tickets da Qualidade:

```http
GET http://localhost:8084/tickets-db/qualidade
```

Tickets do Desenvolvimento:

```http
GET http://localhost:8084/tickets-db/desenvolvimento
```

## Banco de dados

A aplicação utiliza H2 Database para persistência local.

Console H2:

```text
http://localhost:8084/h2-console
```

Configuração:

```text
JDBC URL: jdbc:h2:file:./data/movidesk-db
User Name: sa
Password: deixe vazio
```

## Segurança

A aplicação realiza somente consultas na API do Movidesk utilizando requisições GET.

Ela não realiza nenhuma alteração nos tickets, como:

* editar chamados;
* excluir tickets;
* adicionar comentários;
* finalizar atendimentos.
