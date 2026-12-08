<!-- Guia para executar, integrar e verificar a API. -->
# Nail API

Backend do Nail Design Studio em Java 21, Spring Boot e MySQL. A API inicia na porta 8080. A documentação interativa está em [Swagger UI](http://localhost:8080/swagger-ui/index.html), e o contrato está em [OpenAPI](http://localhost:8080/v3/api-docs).

## Executar localmente

1. Execute `create-ycc.sql` para criar as tabelas em um esquema `nail_api` vazio. Se o esquema de desenvolvimento já contém tabelas de uma versão anterior e pode ser descartado, recrie o esquema antes de executar o script.
2. Se ainda não houver um `nail-api/.env`, copie `nail-api/.env.example`. Preencha as credenciais de uma conta MySQL com permissões `SELECT`, `INSERT`, `UPDATE` e `DELETE` em `nail_api`. O `.env` é ignorado pelo Git e é lido ao executar pela raiz do workspace ou pela pasta `nail-api`. Use o formato `CHAVE=valor` sem aspas. As mesmas chaves também podem ser configuradas como variáveis de ambiente.
3. Para provisionar o primeiro administrador, informe `NAIL_ADMIN_EMAIL` antes de iniciar. `NAIL_ADMIN_NAME` define o nome exibido. Consulte o identificador no banco com `SELECT id FROM users WHERE email = 'admin@exemplo.com';`.
4. Execute `.\mvnw.cmd spring-boot:run` no Windows ou `./mvnw spring-boot:run` em outras plataformas. Para validar o projeto, execute `.\mvnw.cmd verify` ou `./mvnw verify`.

O CORS permite `localhost:5173` e `127.0.0.1:5173` por padrão. Use `NAIL_CORS_ORIGINS` para informar origens explícitas, separadas por vírgulas. Configure `NAIL_PUBLIC_URL` com a origem pública da API para gerar os links das fotos. O fuso padrão do estúdio é `America/Sao_Paulo`.

## Testes e cobertura

`mvnw test` executa somente os testes unitários JUnit. `mvnw verify` também executa a suíte de integração e falha se os testes unitários não cobrirem pelo menos 80% das linhas do backend. O relatório JaCoCo fica em `target/site/jacoco/index.html`.

## Contratos HTTP

O cadastro em `POST /api/v1/users` devolve o ID do cliente. A API funciona sem login, senha de conta, token ou cookie de sessão. Informe `X-User-Id` nas operações que precisam selecionar uma conta ou um perfil administrativo. O ID é um dado da requisição e qualquer cliente pode informá-lo. Use esta versão em ambiente local ou controlado.

- **Perfil:** `GET`, `PATCH` e `DELETE /api/v1/users/me` usam `X-User-Id` para selecionar a conta. O cadastro público continua criando clientes.
- **Catálogo:** `/catalog` é o caminho principal. `/services` continua como alias do frontend. Listar os ativos, ver detalhes de um serviço ativo e ler suas fotos são consultas públicas. Para listar todos em `GET /catalog/admin`, criar, editar ou desativar um serviço, informe o ID administrativo. Para criar ou editar, envie a parte `service` como JSON e a parte opcional `foto` como JPEG, PNG ou WebP.
- **Agenda:** `GET /appointments/availability` é público. `POST /appointments` recebe `userId` no corpo e vincula a reserva a essa conta. Para listar a agenda individual, envie `userId` na query ou `X-User-Id`. Para consultar a agenda global, envie só o cabeçalho com um ID administrativo. Remarcação e cancelamento usam o cabeçalho com o ID vinculado à reserva.
- **Conclusão:** `PATCH /appointments/{id}/status` recebe o ID administrativo no cabeçalho. Para concluir, envie `COMPLETED` em `status` e informe `finalValue`. Concluir duas vezes com o mesmo valor devolve o atendimento já concluído.
- **Financeiro e painel:** `GET /finance/revenues`, `GET /finance/summary` e `GET /dashboard/summary` usam o ID administrativo no cabeçalho. As consultas financeiras aceitam `month` e `year`. Por padrão, usam o mês e o ano atuais.

A agenda oferece horários de segunda a sábado às 08:00, 11:00, 14:00 e 17:00. A duração do serviço determina quais horários seguintes continuam livres.

O contrato do frontend em `origin/refactor/frontend-home` ainda aponta para as antigas rotas de login e cadastro. Use o Swagger ou um cliente HTTP para experimentar o novo cadastro e as rotas que recebem `X-User-Id` até que a integração da interface seja atualizada.
