<!-- Guia para executar, integrar e verificar a API. -->
# Nail API

Backend do Nail Design Studio em Java 21, Spring Boot, MySQL e OCI Object Storage. A API inicia na porta 8080. A documentação interativa está em [Swagger UI](http://localhost:8080/swagger-ui/index.html), e o contrato está em [OpenAPI](http://localhost:8080/v3/api-docs).

## Executar localmente

1. Execute `src/main/resources/create-ycc.sql` para criar as tabelas em um esquema `nail_api` vazio. Se o esquema de desenvolvimento já contém tabelas de uma versão anterior e pode ser descartado, recrie o esquema antes de executar o script.
2. Copie `.env.example` para `.env`. Preencha as credenciais MySQL e as variáveis `NAIL_OCI_*` do bucket OCI Object Storage. O `.env` é ignorado pelo Git e é lido ao executar pela raiz do workspace ou pela pasta `nail-api`.
3. Para provisionar o primeiro administrador, informe `NAIL_ADMIN_EMAIL` e `NAIL_ADMIN_PASSWORD` (mínimo 8 caracteres) antes de iniciar. `NAIL_ADMIN_NAME` e `NAIL_ADMIN_PHONE` são opcionais.
4. Execute `.\mvnw.cmd spring-boot:run` no Windows ou `./mvnw spring-boot:run` em outras plataformas. Para validar o projeto, execute `.\mvnw.cmd verify` ou `./mvnw verify`.

O CORS permite `localhost:5173` e `127.0.0.1:5173` por padrão, aceitando `Content-Type`, `Accept` e `X-User-Id`. O fuso padrão do estúdio é `America/Sao_Paulo`.

## Testes e cobertura

`mvnw test` executa somente os testes unitários JUnit. `mvnw verify` também executa a suíte de integração e falha se os testes unitários não cobrirem pelo menos 80% das linhas do backend. O relatório clássico do JaCoCo fica em `target/site/jacoco/index.html`, e a dashboard interativa gerada a partir do `jacoco.xml` fica em `target/site/jacoco/dashboard.html`.

## Contratos HTTP

A autenticação é simples e validada diretamente no backend e no banco de dados (sem JWT, sem cookie e sem provedor externo): `POST /auth/register` e `POST /auth/login` validam e-mail e senha (BCrypt) no MySQL e retornam `{ id, name, email, phone, userType }` para o frontend salvar em `sessionStorage` e enviar o `id` no cabeçalho `X-User-Id` nas rotas protegidas.

- **Autenticação:** `POST /auth/register` exige `name`, `email`, `password` (8 a 128 caracteres) e `phone` (padrão ITU-T E.164 `^\+[1-9][0-9]{7,14}$`), cria um cliente ativo e devolve `UserResponse` (`201`). `POST /auth/login` valida `email` e `password` de contas ativas no banco e devolve `UserResponse` (`200`) ou `401`.
- **Perfil:** `GET`, `PATCH` e `DELETE /api/v1/users/me` usam `X-User-Id`. Ao desativar a conta em `DELETE /api/v1/users/me`, todos os agendamentos futuros abertos da conta são cancelados automaticamente e seus horários são liberados.
- **Catálogo:** `/catalog` é o caminho principal e `/services` funciona como alias. Listar ativos, ver detalhes e consultar a URL da foto de serviços ativos são públicos. Para `GET /catalog/admin`, criar, editar ou desativar serviços, informe `X-User-Id` de um administrador. Imagens (JPEG, PNG ou WebP até 5 MB) são enviadas ao bucket OCI Object Storage; o banco guarda chave e URL pública, e `GET /catalog/{id}/photo` retorna `{ "photoUrl": "..." }`.
- **Agenda:** `GET /appointments/availability` é público (aceita `excludeAppointmentId` opcional para remarcação). `POST /appointments` aceita `userId` no corpo e/ou `X-User-Id`. `GET /appointments` aceita `X-User-Id` e/ou `userId` (para agenda global, envie apenas `X-User-Id` de um admin). Remarcação e cancelamento usam `X-User-Id` do dono da reserva; a remarcação valida os mesmos horários disponíveis da agenda (segunda a sábado às 08:00, 11:00, 14:00 e 17:00, sem sobreposição).
- **Conclusão:** `PATCH /appointments/{id}/status` exige `X-User-Id` administrativo. Concluir exige `finalValue` e atendimento já iniciado, criando exatamente uma receita.
- **Financeiro e painel:** `GET /finance/revenues`, `GET /finance/summary` e `GET /dashboard/summary` exigem `X-User-Id` administrativo. O painel retorna `adminName`, `startDate`, `endDate`, `kpis` (`totalAppointments`, `completedAppointments`, `completedRevenue`, `cancelledAppointments`, `previousCancelledAppointments`, `cancellationRate`, `averageTicket`) e `appointmentsByDay` (`date`, `created`, `completed`, `cancelled`).
