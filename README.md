# API de Estoque e Pedidos (Java / Spring Boot)

API REST de controle de estoque e pedidos: cadastro de produtos, busca com paginação,
criação de pedidos com baixa de estoque, total calculado no servidor e acompanhamento
de status (cancelar devolve o estoque). Inclui uma página de demonstração simples
servida pelo próprio aplicativo.

![Demonstração](docs/screenshots/demo.jpg)

## Stack

- **Java 21** + **Spring Boot 3.5** (Spring Web, Spring Data JPA, Bean Validation, Actuator)
- **Maven** (com wrapper `./mvnw`)
- **H2** em memória para desenvolvimento e testes
- **PostgreSQL** no perfil `postgres`, configurado por variáveis de ambiente
- **JUnit 5 + MockMvc** nos testes

## Como rodar

Pré-requisito: JDK 21 instalado.

```bash
./mvnw spring-boot:run
```

A aplicação sobe em `http://localhost:8080` já com produtos de exemplo (perfil `dev`):

- Página de demonstração: `http://localhost:8080/`
- Saúde do serviço: `http://localhost:8080/actuator/health`

Para gerar o jar e executar:

```bash
./mvnw package
java -jar target/api-estoque-pedidos-0.0.1-SNAPSHOT.jar
```

### PostgreSQL (perfil `postgres`)

Nenhum segredo fica no código. Defina as variáveis no ambiente e ative o perfil:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/estoque
export DB_USERNAME=seu_usuario
export DB_PASSWORD=sua_senha
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Endpoints

### Produtos

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` | `/api/produtos` | Cria um produto |
| `GET` | `/api/produtos?busca=&categoria=&page=&size=` | Lista produtos ativos, com busca por nome, filtro por categoria e paginação |
| `GET` | `/api/produtos/{id}` | Detalha um produto |
| `PUT` | `/api/produtos/{id}` | Atualiza um produto |
| `DELETE` | `/api/produtos/{id}` | Desativa o produto (exclusão lógica; pedidos antigos continuam íntegros) |

```bash
curl -X POST http://localhost:8080/api/produtos \
  -H "Content-Type: application/json" \
  -d '{"nome":"Camiseta básica","categoria":"Camisetas","preco":49.90,"estoque":10}'

curl "http://localhost:8080/api/produtos?busca=camiseta&size=5"
```

### Pedidos

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` | `/api/pedidos` | Cria pedido, baixa o estoque e calcula o total no servidor |
| `GET` | `/api/pedidos?page=&size=` | Lista pedidos (mais recentes primeiro) |
| `GET` | `/api/pedidos/{id}` | Detalha um pedido com itens |
| `PATCH` | `/api/pedidos/{id}/status` | Atualiza o status |

Fluxo de status: `RECEBIDO → CONFIRMADO → ENVIADO`. Cancelar (`CANCELADO`) é permitido
a partir de `RECEBIDO` ou `CONFIRMADO` e devolve os itens ao estoque. `ENVIADO` e
`CANCELADO` são estados finais.

```bash
curl -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -d '{"itens":[{"produtoId":1,"quantidade":2},{"produtoId":8,"quantidade":1}]}'

curl -X PATCH http://localhost:8080/api/pedidos/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"CONFIRMADO"}'
```

### Erros

Todas as respostas de erro seguem o mesmo formato JSON:

```json
{
  "timestamp": "2026-12-21T11:30:00",
  "status": 409,
  "erro": "Conflict",
  "mensagem": "Estoque insuficiente para 'Camiseta básica': disponível 2, solicitado 3",
  "campos": null
}
```

- `400` — dados inválidos (o campo `campos` indica o que corrigir)
- `404` — produto ou pedido não encontrado
- `409` — estoque insuficiente ou transição de status inválida

## Testes

```bash
./mvnw test
```

A suíte cobre o CRUD de produtos, validação, busca/paginação, criação de pedido com
baixa de estoque, estoque insuficiente, cancelamento devolvendo estoque e o fluxo de
status. São **16 testes** (JUnit 5 + MockMvc, banco H2).

## Estrutura

```
src/main/java/br/com/gabrielgama/estoque/
├── config/       # seed de produtos de exemplo (perfil dev)
├── controller/   # endpoints REST e tratamento padronizado de erros
├── domain/       # entidades JPA (Produto, Pedido, ItemPedido)
├── dto/          # records de entrada/saída com Bean Validation
├── repository/   # Spring Data JPA
└── service/      # regras de negócio (estoque, total, status)
```

## Roadmap

- Autenticação JWT para os endpoints de escrita
- Migrações com Flyway no lugar do `ddl-auto`
- Documentação OpenAPI/Swagger
- Deploy público da demonstração
