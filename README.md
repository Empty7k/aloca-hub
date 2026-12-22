# AlocaHub

AlocaHub é uma API para organizar o recrutamento e a alocação de profissionais. O objetivo do produto é reunir o cadastro de candidatos, colaboradores e empresas e acompanhar os vínculos entre profissionais e empresas.

## O que está disponível

A versão atual implementa os catálogos usados nesses fluxos. Os módulos de candidatos, colaboradores, empresas e alocações fazem parte do escopo do produto.

| Catálogo | Rota | Operações disponíveis |
| --- | --- | --- |
| Cargos | `/cargos` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |
| Cursos | `/cursos` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |
| Instituições de ensino | `/instituicoes` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização, exclusão lógica e importação CSV (`/instituicoes/importacoes`, consulta e erros paginados) |
| Linguagens de programação | `/linguagens` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |
| Trilhas de desenvolvimento | `/trilhas` | Cadastro (`Location`), consulta por ID, listagem paginada com filtro por nome (`PagedModel`), atualização e exclusão lógica |

Os erros HTTP seguem o padrão RFC 9457 (`ProblemDetail` / `application/problem+json`). O Liquibase aplica as migrações, índices únicos parciais *case-insensitive* para soft delete e as cargas iniciais de trilhas e linguagens. O banco também inclui as tabelas de controle e de erros por linha para o fluxo de importação de instituições.

## Desenvolvimento local

O back-end usa Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL e Liquibase. Para executar localmente, tenha Java 21 e Docker Compose disponíveis.

1. Na pasta `backend`, copie `.env.example` para `.env` e preencha os valores de banco, usuário e senha. Use valores correspondentes nas variáveis `POSTGRES_*` e `DB_*`.

   ```bash
   cd backend
   cp .env.example .env
   ```

2. Inicie o PostgreSQL e aguarde o banco aceitar conexões. Em seguida, execute a API com o Maven Wrapper.

   ```bash
   docker compose up -d postgres
   bash ./mvnw spring-boot:run
   ```

3. Confirme que a API está executando com uma consulta ao catálogo de linguagens.

   ```bash
   curl --fail http://localhost:8080/linguagens
   ```

## Documentação e observabilidade

Com a API em execução:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **Especificação OpenAPI (JSON):** `http://localhost:8080/v3/api-docs`
- **Health check e probes:** `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- **Informações da aplicação:** `/actuator/info`

## Testes

Execute a suíte de testes unitários, `@WebMvcTest` e integração a partir da pasta `backend`:

```bash
cd backend
bash ./mvnw test
```

O teste `AlocaHubIntegrationTest` utiliza **Testcontainers** com `postgres:18-alpine` automaticamente quando o Docker está disponível (validando as migrações Liquibase, `ddl-auto: validate`, *soft delete* com índices únicos parciais, importação CSV, Actuator e OpenAPI) e é pulado sem erro quando o Docker não está ativo.

## Organização do back-end

A API separa o contrato HTTP, os casos de uso, as regras de negócio e a persistência no fluxo `controller → usecase → service → repository`. Os DTOs definem os dados de entrada e saída. As migrações ficam em `backend/src/main/resources/db/changelog`.

Mantido por **David Alex**.
