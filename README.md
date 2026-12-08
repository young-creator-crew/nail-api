# Nail API

A Nail API é o backend do Nail Design Studio. Ela gerencia perfis de clientes, catálogo de serviços, agendamentos e receitas dos atendimentos concluídos. O projeto usa Java 21, Spring Boot e MySQL.

## Como rodar localmente

### 1. Prepare o ambiente

Instale o Git, o JDK 21 e o MySQL 8.4. Deixe o servidor MySQL em execução e tenha acesso a uma conta administrativa para preparar o banco. O projeto inclui o Maven Wrapper, que baixa o Maven e as dependências na primeira execução.

```sh
git clone https://github.com/young-creator-crew/nail-api.git
cd nail-api
java -version
mysql --version
```

Se o terminal não encontrar `mysql`, use o caminho completo do executável ou abra o script SQL no MySQL Workbench.

### 2. Crie o esquema e configure o usuário da API

Na raiz do repositório, execute o script com uma conta administrativa do MySQL. O comando solicita a senha dessa conta.

```sh
mysql -u root -p --execute="source create-ycc.sql"
```

Se precisar criar o usuário local sugerido no `.env.example`, abra o console com `mysql -u root -p` e execute o SQL abaixo. Substitua `sua_senha_local` antes de executar. Se já tiver uma conta com essas permissões, use seus dados no próximo passo.

```sql
CREATE USER 'nail_api_dev'@'localhost' IDENTIFIED BY 'sua_senha_local';
GRANT SELECT, INSERT, UPDATE, DELETE ON nail_api.* TO 'nail_api_dev'@'localhost';
```

O script prepara um esquema vazio. Se estiver reaproveitando um esquema de desenvolvimento de uma versão anterior, confira a estrutura das tabelas antes de aplicar o script.

### 3. Preencha o arquivo de configuração

Se ainda não tiver um `.env`, copie o arquivo de exemplo.

**Windows (PowerShell)**

```powershell
Copy-Item .env.example .env
```

**Linux ou macOS**

```sh
cp .env.example .env
```

Em `.env`, ajuste `NAIL_DB_URL` para o endereço JDBC do seu MySQL, `NAIL_DB_USER` para a conta da aplicação e `NAIL_DB_PASSWORD` para a senha dessa conta. O exemplo usa `jdbc:mysql://localhost:3306/nail_api`. Preencha no formato `CHAVE=valor`, sem aspas. O Git ignora o `.env`.

Para usar as rotas administrativas, defina também `NAIL_ADMIN_EMAIL` e, se desejar, `NAIL_ADMIN_NAME`. A API provisiona essa conta na inicialização.

### 4. Inicie a API

**Windows (PowerShell)**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux ou macOS**

```sh
./mvnw spring-boot:run
```

Aguarde a mensagem `Started NailApiApplication`. A porta padrão é `8080`. Para encerrar, pressione `Ctrl+C` no terminal.
