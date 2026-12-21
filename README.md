# API de Estoque e Pedidos (Java / Spring Boot)

API REST de controle de estoque e pedidos: cadastro de produtos, busca com paginação,
criação de pedidos com baixa de estoque, total calculado no servidor e acompanhamento
de status (cancelar devolve o estoque). Leitura pública e escrita protegida por
**autenticação JWT**; schema versionado com **Flyway** (H2 e PostgreSQL) e
documentação **OpenAPI/Swagger**. Inclui uma página de demonstração simples
servida pelo próprio aplicativo.

![Demonstração](docs/screenshots/demo.jpg)

## Stack

- **Java 21** + **Spring Boot 3.5** (Spring Web, Spring Data JPA, Bean Validation, Actuator)
- **Spring Security + JWT** (jjwt): GET público, POST/PUT/PATCH/DELETE só com token
- **Flyway**: migrations versionadas em `src/main/resources/db/migration`
  (V1 schema, V2 produtos de exemplo); Hibernate em `ddl-auto=validate`
- **springdoc-openapi**: Swagger UI em `/swagger-ui.html`, JSON em `/v3/api-docs`
- **Maven** (com wrapper `./mvnw`)
- **H2** em memória para desenvolvimento e testes
- **PostgreSQL** no perfil `postgres`, configurado por variáveis de ambiente
- **JUnit 5 + MockMvc** nos testes, incluindo integração login → produto → pedido

## Como rodar

Pré-requisito: JDK 21 instalado.

```bash
./mvnw spring-boot:run
```

A aplicação sobe em `http://localhost:8080` já com os produtos de exemplo da
migration V2 do Flyway:

- Página de demonstração: `http://localhost:8080/` (login demo automático)
- Documentação da API: `http://localhost:8080/swagger-ui.html`
- Saúde do serviço: `http://localhost:8080/actuator/health`

Para gerar o jar e executar:

```bash
./mvnw package
java -jar target/api-estoque-pedidos-0.0.1-SNAPSHOT.jar
```

### PostgreSQL (perfil `postgres`)

Nenhum segredo fica no código. Defina as variáveis no ambiente e ative o perfil.
O Flyway cria o schema e carrega os produtos de exemplo na primeira subida;
nas seguintes, aplica só as migrations novas.

```bash
export DB_URL=jdbc:postgresql://localhost:5432/estoque
export DB_USERNAME=seu_usuario
export DB_PASSWORD=sua_senha
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

Para um PostgreSQL local rápido, há um `docker-compose.yml` na raiz:

```bash
docker compose up -d
DB_URL=jdbc:postgresql://localhost:5432/estoque DB_USERNAME=estoque DB_PASSWORD=estoque \
  ./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

### Autenticação (JWT)

Leitura (`GET`) é pública. Escrita (`POST`, `PUT`, `PATCH`, `DELETE`) exige um
token JWT obtido no login do admin:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
# {"token":"eyJ...","tipo":"Bearer","expiraEmSegundos":7200}

curl -X POST http://localhost:8080/api/produtos \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"nome":"Camiseta básica","categoria":"Camisetas","preco":49.90,"estoque":10}'
```

As credenciais padrão (`admin`/`admin123`) e o segredo JWT padrão servem apenas
para desenvolvimento local e para a demonstração pública. Em produção, defina
no ambiente: `ADMIN_USERNAME`, `ADMIN_PASSWORD` e `JWT_SECRET` (valor próprio,
com pelo menos 32 caracteres). A validade do token é configurável com
`JWT_EXPIRATION_MINUTES` (padrão: 120).

## Endpoints

Documentação interativa completa (com botão **Authorize** para o token) em
`/swagger-ui.html`. Rotas marcadas com 🔒 exigem `Authorization: Bearer <token>`.

### Autenticação

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` | `/api/auth/login` | Login do admin; retorna o token JWT |

### Produtos

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` 🔒 | `/api/produtos` | Cria um produto |
| `GET` | `/api/produtos?busca=&categoria=&page=&size=` | Lista produtos ativos, com busca por nome, filtro por categoria e paginação |
| `GET` | `/api/produtos/{id}` | Detalha um produto |
| `PUT` 🔒 | `/api/produtos/{id}` | Atualiza um produto |
| `DELETE` 🔒 | `/api/produtos/{id}` | Desativa o produto (exclusão lógica; pedidos antigos continuam íntegros) |

```bash
curl "http://localhost:8080/api/produtos?busca=camiseta&size=5"
```

### Pedidos

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` 🔒 | `/api/pedidos` | Cria pedido, baixa o estoque e calcula o total no servidor |
| `GET` | `/api/pedidos?page=&size=` | Lista pedidos (mais recentes primeiro) |
| `GET` | `/api/pedidos/{id}` | Detalha um pedido com itens |
| `PATCH` 🔒 | `/api/pedidos/{id}/status` | Atualiza o status |

Fluxo de status: `RECEBIDO → CONFIRMADO → ENVIADO`. Cancelar (`CANCELADO`) é permitido
a partir de `RECEBIDO` ou `CONFIRMADO` e devolve os itens ao estoque. `ENVIADO` e
`CANCELADO` são estados finais.

```bash
curl -X POST http://localhost:8080/api/pedidos \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{"itens":[{"produtoId":1,"quantidade":2},{"produtoId":8,"quantidade":1}]}'

curl -X PATCH http://localhost:8080/api/pedidos/1/status \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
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
- `401` — escrita sem token, token inválido/expirado ou login incorreto
- `404` — produto ou pedido não encontrado
- `409` — estoque insuficiente ou transição de status inválida

## Testes

```bash
./mvnw test
```

A suíte cobre o CRUD de produtos, validação, busca/paginação, criação de pedido com
baixa de estoque, estoque insuficiente, cancelamento devolvendo estoque, o fluxo de
status e a integração completa de autenticação (login → criar produto → pedido →
baixa de estoque, 401 sem token, seed do Flyway e OpenAPI acessível).
São **21 testes** (JUnit 5 + MockMvc, banco H2 com migrations do Flyway).

## Estrutura

```
src/main/java/br/com/gabrielgama/estoque/
├── config/       # OpenAPI/Swagger
├── controller/   # endpoints REST (produtos, pedidos, auth) e erros padronizados
├── domain/       # entidades JPA (Produto, Pedido, ItemPedido)
├── dto/          # records de entrada/saída com Bean Validation
├── repository/   # Spring Data JPA
├── security/     # Spring Security, filtro e serviço JWT
└── service/      # regras de negócio (estoque, total, status)

src/main/resources/db/migration/   # migrations Flyway (V1 schema, V2 seed)
```

## Roadmap

- ~~Autenticação JWT para os endpoints de escrita~~ ✅
- ~~Migrações com Flyway no lugar do `ddl-auto`~~ ✅
- ~~Documentação OpenAPI/Swagger~~ ✅
- ~~Deploy público da demonstração~~ ✅
- Usuários persistidos no banco (hoje o admin vem de variáveis de ambiente)
- Testes de integração com PostgreSQL real (Testcontainers)
