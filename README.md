# AlocaHub

AlocaHub é uma API para organizar o recrutamento e a alocação de profissionais. O objetivo do produto é reunir o cadastro de candidatos, colaboradores e empresas e acompanhar os vínculos entre profissionais e empresas.

## O que está disponível

A versão atual implementa os catálogos usados nesses fluxos. Os módulos de candidatos, colaboradores, empresas e alocações fazem parte do escopo do produto.

| Catálogo | Rota | Operações disponíveis |
| --- | --- | --- |
| Cargos | `/cargos` | Cadastro, consulta por ID, listagem paginada, atualização e exclusão lógica |
| Cursos | `/cursos` | Cadastro e consulta por ID |
| Instituições de ensino | `/instituicoes` | Cadastro, consulta por ID e atualização |
| Linguagens de programação | `/linguagens` | Cadastro, consulta por ID, listagem paginada, atualização e exclusão lógica |
| Trilhas de desenvolvimento | `/trilhas` | Cadastro, consulta por ID e atualização |

O Liquibase aplica as migrações e as cargas iniciais de trilhas e linguagens. O banco também inclui as tabelas de controle e de erros por linha para o fluxo de importação de instituições.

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

## Organização do back-end

A API separa o contrato HTTP, os casos de uso, as regras de negócio e a persistência no fluxo `controller → usecase → service → repository`. Os DTOs definem os dados de entrada e saída. As migrações ficam em `backend/src/main/resources/db/changelog`.

Mantido por **David Alex**.
