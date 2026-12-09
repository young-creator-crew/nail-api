# Nail API

A Nail API é o backend do **Nail Design Studio**. Ela gerencia autenticação e perfis de usuários, catálogo de serviços com imagens no OCI Object Storage, agendamentos com controle de disponibilidade e concorrência, receitas de atendimentos concluídos e indicadores do painel administrativo.

## Tecnologias

- **Java 21** e **Spring Boot 4.2.0** (Spring MVC, Spring Data JPA / Hibernate, Bean Validation)
- **Spring Security Crypto** (`BCryptPasswordEncoder`) para hash de senhas
- **MySQL 8.4** (persistência em produção/desenvolvimento) e **H2** (testes de integração)
- **Oracle Cloud Infrastructure (OCI) Object Storage** (`spring-cloud-oci-starter-storage`) para armazenamento de fotos do catálogo
- **Springdoc OpenAPI / Swagger UI** para documentação interativa
- **JUnit 5** e **JaCoCo** (cobertura mínima de 80% de linhas nos testes unitários)

## Estrutura do projeto

```text
src/
├── main/
│   ├── java/school/sptech/nail_api/
│   │   ├── config/      # Bootstrap do admin, CORS, Clock, BCrypt e metadados OpenAPI
│   │   ├── controller/  # Rotas REST (Auth, User, Catalog, Appointment, Finance, Dashboard)
│   │   ├── dto/         # Contratos de entrada, saída e padronização de erros
│   │   ├── entity/      # Entidades JPA e enums de domínio
│   │   ├── exception/   # Exceções de negócio por domínio e GlobalExceptionHandler
│   │   ├── mapper/      # Conversões entre entidades e DTOs
│   │   ├── repository/  # Repositórios Spring Data JPA e locks de concorrência
│   │   ├── service/     # Regras de negócio (autenticação, catálogo, agenda e financeiro)
│   │   └── storage/     # Integração com OCI Object Storage para fotos do catálogo
│   └── resources/
│       ├── application.properties
│       ├── create-ycc.sql   # Criação do esquema e tabelas (MySQL 8.4)
│       └── insert-ycc.sql   # Massa de dados opcional para testes locais
└── test/
    ├── java/school/sptech/nail_api/  # Testes unitários e de integração (*IT)
    └── resources/application-test.properties
```

## Como rodar localmente

### 1. Prepare o ambiente

Instale o Git, o JDK 21 e o MySQL 8.4. Deixe o servidor MySQL em execução e tenha acesso a uma conta administrativa para preparar o banco. O projeto inclui o Maven Wrapper, que baixa o Maven e as dependências na primeira execução.

```sh
git clone https://github.com/young-creator-crew/nail-api.git
cd nail-api
java -version
mysql --version
```

Se o terminal não encontrar `mysql`, use o caminho completo do executável ou abra os scripts SQL no MySQL Workbench.

### 2. Crie o esquema e configure o usuário da API

Na raiz do repositório, execute o script de criação do esquema com uma conta administrativa do MySQL (o comando solicita a senha):

```sh
mysql -u root -p --execute="source src/main/resources/create-ycc.sql"
```

Se precisar criar o usuário local sugerido no `.env.example`, abra o console com `mysql -u root -p` e execute o SQL abaixo (substituindo `sua_senha_local`):

```sql
CREATE USER 'nail_api_dev'@'localhost' IDENTIFIED BY 'sua_senha_local';
GRANT SELECT, INSERT, UPDATE, DELETE ON nail_api.* TO 'nail_api_dev'@'localhost';
```

O script `create-ycc.sql` prepara um esquema `nail_api` vazio (incluindo a linha fixa em `schedule_lock` usada para serializar reservas). Como a aplicação usa `spring.jpa.hibernate.ddl-auto=validate`, se estiver reaproveitando um banco antigo, recrie o esquema antes de aplicar o script.

#### Massa de dados de teste (opcional)

Após iniciar a API pela primeira vez (para provisionar o admin `id = 1`) e cadastrar um cliente principal (`id = 2`), você pode popular serviços, agendamentos e receitas de exemplo com:

```sh
mysql -u root -p --execute="source src/main/resources/insert-ycc.sql"
```

O script preserva os usuários `id = 1` e `id = 2`, adiciona clientes simulados (senha padrão `Cliente123!`), serviços ativos/inativos e movimentação relativa à data atual (`CURDATE()`) para testar catálogo, disponibilidade, financeiro e dashboard.

### 3. Configure as variáveis de ambiente

Copie o arquivo de exemplo para criar o `.env` local (ignorado pelo Git e lido automaticamente ao executar pela raiz do workspace ou pela pasta `nail-api`):

**Windows (PowerShell)**

```powershell
Copy-Item .env.example .env
```

**Linux ou macOS**

```sh
cp .env.example .env
```

Preencha o `.env` no formato `CHAVE=valor`, sem aspas:

| Variável | Obrigatória | Padrão | Descrição |
| --- | --- | --- | --- |
| `NAIL_DB_URL` | Sim | `jdbc:mysql://localhost:3306/nail_api` | URL JDBC do MySQL com host, porta e esquema |
| `NAIL_DB_USER` | Sim | `root` | Usuário MySQL com permissão em `nail_api` |
| `NAIL_DB_PASSWORD` | Sim | *(vazio)* | Senha da conta MySQL |
| `NAIL_CORS_ORIGINS` | Não | `http://localhost:5173,http://127.0.0.1:5173` | Origens permitidas pelo CORS, separadas por vírgula |
| `NAIL_TIME_ZONE` | Não | `America/Sao_Paulo` | Fuso horário da agenda e dos relatórios financeiros |
| `NAIL_OCI_STORAGE_ENABLED` | Não | `true` | Habilita a integração com o OCI Object Storage |
| `NAIL_OCI_REGION` | Para upload | `sa-saopaulo-1` | Região do bucket na OCI |
| `NAIL_OCI_COMPARTMENT_ID` | Para upload | *(vazio)* | OCID do compartimento na OCI |
| `NAIL_OCI_CONFIG_TYPE` | Não | `FILE` | Tipo de autenticação do Spring Cloud OCI |
| `NAIL_OCI_CONFIG_FILE` | Não | `~/.oci/config` | Caminho do arquivo de credenciais da OCI |
| `NAIL_OCI_CONFIG_PROFILE` | Não | `DEFAULT` | Perfil lido no arquivo de configuração da OCI |
| `NAIL_OCI_BUCKET_NAME` | Para upload | *(vazio)* | Nome do bucket onde as fotos dos serviços são salvas |
| `NAIL_OCI_NAMESPACE` | Opcional | *(vazio)* | Namespace do Object Storage (consultado via API se omitido) |
| `NAIL_OCI_PUBLIC_BASE_URL` | Opcional | *(vazio)* | URL pública base (ex.: CDN ou prefixo público/PAR do bucket) |
| `NAIL_ADMIN_EMAIL` | Opcional | *(vazio)* | E-mail do administrador provisionado na inicialização |
| `NAIL_ADMIN_NAME` | Opcional | `Administrator` | Nome do administrador inicial |
| `NAIL_ADMIN_PASSWORD` | Se `NAIL_ADMIN_EMAIL` definido | *(vazio)* | Senha do administrador inicial (mínimo 8 caracteres) |
| `NAIL_ADMIN_PHONE` | Opcional | *(vazio)* | Telefone do administrador em formato ITU-T E.164 (ex.: `+5511999999999`) |

### 4. Inicie a API

**Windows (PowerShell)**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux ou macOS**

```sh
./mvnw spring-boot:run
```

Aguarde a mensagem `Started NailApiApplication`. A porta padrão é `8080`. Para encerrar, pressione `Ctrl+C`.

### 5. Confira a conexão e explore as rotas

Em outro terminal, consulte o catálogo público. Em um banco recém-criado, o retorno esperado é HTTP `200` com `[]`:

**Windows (PowerShell)**

```powershell
Invoke-RestMethod http://localhost:8080/catalog
```

**Linux ou macOS**

```sh
curl -i http://localhost:8080/catalog
```

Acesse a documentação interativa com a API em execução:

- [Swagger UI](http://localhost:8080/swagger-ui/index.html)
- [Especificação OpenAPI (3.0)](http://localhost:8080/v3/api-docs)

Para obter o `id` de uma conta (usado no cabeçalho `X-User-Id` das rotas autenticadas e administrativas), faça login em `POST /auth/login` com o e-mail e a senha cadastrados (ou do administrador provisionado via `.env`).

## Visão geral das rotas

A autenticação é validada diretamente no banco de dados com senhas em BCrypt (sem JWT ou cookies): `POST /auth/register` e `POST /auth/login` retornam `{ id, name, email, phone, userType }` para o frontend enviar o `id` no cabeçalho `X-User-Id`.

| Domínio | Rotas principais | Acesso / Observações |
| --- | --- | --- |
| **Autenticação** | `POST /auth/register`, `POST /auth/login` | Público. Senha de 8 a 128 caracteres; telefone no padrão ITU-T E.164 (`^\+[1-9][0-9]{7,14}$`). |
| **Perfil** | `GET`, `PATCH`, `DELETE /api/v1/users/me` | Exige `X-User-Id`. `DELETE` desativa a conta logicamente e cancela agendamentos futuros abertos. |
| **Catálogo** | `GET /catalog`, `GET /catalog/{id}`, `GET /catalog/{id}/photo` | Público para serviços ativos (`/services` funciona como alias). |
| **Catálogo (Admin)** | `GET /catalog/admin`, `POST /catalog`, `PUT /catalog/{id}`, `PATCH /catalog/{id}/deactivate` | Exige `X-User-Id` de administrador. Envio em `multipart/form-data` com parte `service` (JSON) e `foto` opcional (JPEG, PNG ou WebP até 5 MB no OCI Object Storage). |
| **Agenda** | `GET /appointments/availability`, `GET /appointments`, `POST /appointments`, `PATCH /appointments/{id}/reschedule`, `PATCH /appointments/{id}/cancel`, `PATCH /appointments/{id}/status` | Disponibilidade é pública (`excludeAppointmentId` opcional para remarcação). Horários fixos de segunda a sábado às `08:00`, `11:00`, `14:00` e `17:00`. `PATCH .../status` exige admin; concluir requer `finalValue` e atendimento já iniciado, gerando uma única receita. |
| **Financeiro** | `GET /finance/revenues`, `GET /finance/summary` | Exige `X-User-Id` de administrador. Filtra receitas por `month` e `year` da conclusão. |
| **Painel** | `GET /dashboard/summary` | Exige `X-User-Id` de administrador. Intervalo inclusivo (`startDate`/`endDate`, até 366 dias) com KPIs e série diária `appointmentsByDay`. |

Para detalhes completos de contratos e regras de negócio, consulte o guia da API em [HELP.md](HELP.md#contratos-http).

## Testes e cobertura

Na raiz do repositório, execute os testes unitários ou a verificação completa:

**Windows (PowerShell)**

```powershell
# Somente testes unitários
.\mvnw.cmd test

# Testes unitários + integração (H2 em memória) + validação de cobertura JaCoCo
.\mvnw.cmd clean verify
```

**Linux ou macOS**

```sh
./mvnw test
./mvnw clean verify
```

O `verify` executa a suíte de integração com H2 em memória (com o cliente OCI simulado offline) e exige pelo menos **80%** de cobertura unitária de linhas. Ao final, os relatórios JaCoCo são gerados em:

- **Dashboard interativa:** `target/site/jacoco/dashboard.html` (KPIs, gráficos por pacote, distribuição de classes, prioridades de cobertura, filtros e modal por método, gerada automaticamente a partir de `jacoco.xml`)
- **Relatório clássico do JaCoCo:** `target/site/jacoco/index.html`

## Erros comuns de inicialização

- **MySQL 1045 (`Access denied`)**: confira `NAIL_DB_USER`, `NAIL_DB_PASSWORD` no `.env` e as permissões da conta MySQL no esquema `nail_api`.
- **Esquema ou tabelas ausentes / erro de validação do Hibernate**: confira `NAIL_DB_URL` e execute `src/main/resources/create-ycc.sql` em um esquema `nail_api` vazio.
- **`Invalid administrator bootstrap configuration`**: quando `NAIL_ADMIN_EMAIL` está preenchido, informe também `NAIL_ADMIN_PASSWORD` (mínimo 8 caracteres) e, se usar `NAIL_ADMIN_PHONE`, respeite o padrão E.164. O e-mail não pode pertencer a um cliente já existente.
- **Falha ao iniciar ou enviar imagens para o OCI Object Storage**: verifique o arquivo indicado em `NAIL_OCI_CONFIG_FILE` (`~/.oci/config`), o `NAIL_OCI_COMPARTMENT_ID`, `NAIL_OCI_REGION` e `NAIL_OCI_BUCKET_NAME`. Para iniciar sem o cliente OCI ativo, defina `NAIL_OCI_STORAGE_ENABLED=false` (lembrando que o upload de fotos requer o armazenamento ativo).
- **Porta 8080 ocupada**: libere a porta ou defina a variável de ambiente `SERVER_PORT` antes de executar o Maven Wrapper.
