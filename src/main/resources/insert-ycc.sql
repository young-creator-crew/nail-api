-- ============================================================================
-- Massa de dados de teste - Nail Design Studio (schema: nail_api)
-- ============================================================================
-- Requisitos atendidos:
--   - Compatível com MySQL 8.4 e o schema oficial (create-ycc.sql).
--   - Não altera nem colide com os usuários já existentes (id = 1 Admin e id = 2).
--   - Inclui massa completa de agendamentos e receitas para o usuário de id = 2.
--   - Serviços ativos já associados às imagens enviadas ao bucket OCI Object Storage.
--   - Datas relativas a CURDATE(), sempre de segunda a sábado (nunca domingo),
--     nos horários oficiais do estúdio (08:00, 11:00, 14:00 e 17:00), sem conflitos.
--   - Todos os agendamentos COMPLETED possuem exatamente 1 registro em revenues.
--   - Senha padrão dos clientes simulados adicionais: Cliente123!
-- ============================================================================

USE nail_api;

START TRANSACTION;

-- Garante o registro único de lock de agenda
INSERT IGNORE INTO schedule_lock (id) VALUES (1);

-- ============================================================================
-- 1. CLIENTES SIMULADOS ADICIONAIS (preservando id = 1 Admin e id = 2 existente)
-- ============================================================================
-- Hash BCrypt (strength 10) da senha: Cliente123!
SET @pwd_cliente = '$2a$10$u85LowlovT4DYj4L4FwRue4DPCviu.U6pF6B824xJw.R3DcDyzfey';

INSERT IGNORE INTO users (account_name, email, phone, password_hash, account_role, is_active) VALUES
  ('Camila Ferreira',  'camila.ferreira@teste.com',  '+5511988110001', @pwd_cliente, 'CLIENT', TRUE),
  ('Juliana Mendes',   'juliana.mendes@teste.com',   '+5511988110002', @pwd_cliente, 'CLIENT', TRUE),
  ('Beatriz Oliveira', 'beatriz.oliveira@teste.com', '+5511988110003', @pwd_cliente, 'CLIENT', TRUE),
  ('Larissa Costa',    'larissa.costa@teste.com',    '+5511988110004', @pwd_cliente, 'CLIENT', TRUE),
  ('Fernanda Lima',    'fernanda.lima@teste.com',    '+5511988110005', @pwd_cliente, 'CLIENT', FALSE);

SET @u_principal = 2;
SELECT id INTO @u_camila   FROM users WHERE email = 'camila.ferreira@teste.com';
SELECT id INTO @u_juliana  FROM users WHERE email = 'juliana.mendes@teste.com';
SELECT id INTO @u_beatriz  FROM users WHERE email = 'beatriz.oliveira@teste.com';
SELECT id INTO @u_larissa  FROM users WHERE email = 'larissa.costa@teste.com';
SELECT id INTO @u_fernanda FROM users WHERE email = 'fernanda.lima@teste.com';

-- ============================================================================
-- 2. SERVIÇOS E OPÇÕES (COM IMAGENS DO BUCKET OCI)
-- ============================================================================
-- 7 serviços ativos com imagem + 1 serviço inativo sem imagem (para testar filtros Todos/Ativos/Inativos e Reativar)

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES (
  'Alongamento em Fibra de Vidro',
  'Alongamento resistente com acabamento natural, curvatura C personalizada e brilho intenso.',
  TRUE,
  'services/1/73252690-05fa-47cf-b9a6-f3ad59f1205d.webp',
  'https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/grymzeg5weq0/b/nail-fotos/o/services/1/73252690-05fa-47cf-b9a6-f3ad59f1205d.webp'
);
SET @s_fibra = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_fibra, 0, 'APLICACAO',  190.00, 150),
  (@s_fibra, 1, 'MANUTENCAO', 130.00, 120);

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES (
  'Banho de Gel Natural',
  'Camada protetora de gel sobre a unha natural para fortalecer e garantir esmaltação prolongada.',
  TRUE,
  'services/2/2a004a56-bc33-4c4b-b7ab-47bba2911c18.jpg',
  'https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/grymzeg5weq0/b/nail-fotos/o/services/2/2a004a56-bc33-4c4b-b7ab-47bba2911c18.jpg'
);
SET @s_banho = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_banho, 0, 'APLICACAO',  120.00, 90),
  (@s_banho, 1, 'MANUTENCAO',  95.00, 75);

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES (
  'Esmaltação em Gel',
  'Cutilagem cuidadosa combinada com esmaltação em gel de secagem imediata em cabine LED.',
  TRUE,
  'services/3/049f2067-4e37-4b2f-856d-cd2e96c4d7db.jpg',
  'https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/grymzeg5weq0/b/nail-fotos/o/services/3/049f2067-4e37-4b2f-856d-cd2e96c4d7db.jpg'
);
SET @s_esmaltacao = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_esmaltacao, 0, 'APLICACAO',   85.00, 60),
  (@s_esmaltacao, 1, 'MANUTENCAO',  70.00, 50);

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES (
  'Blindagem de Unhas Naturais',
  'Reforço estrutural leve para evitar quebras e descamações mantendo o formato natural.',
  TRUE,
  'services/4/4fdfe243-4e55-45ae-a865-36c67f4c93b2.webp',
  'https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/grymzeg5weq0/b/nail-fotos/o/services/4/4fdfe243-4e55-45ae-a865-36c67f4c93b2.webp'
);
SET @s_blindagem = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_blindagem, 0, 'APLICACAO',   95.00, 75),
  (@s_blindagem, 1, 'MANUTENCAO',  80.00, 60);

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES (
  'Nail Art Minimalista',
  'Decoração artesanal personalizada com traços finos, francesinha moderna ou detalhes delicados.',
  TRUE,
  'services/5/ffcb7be4-be4e-455e-8130-096bc9d7ff5a.jpg',
  'https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/grymzeg5weq0/b/nail-fotos/o/services/5/ffcb7be4-be4e-455e-8130-096bc9d7ff5a.jpg'
);
SET @s_nailart = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_nailart, 0, 'APLICACAO', 110.00, 90);

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES (
  'Alongamento em Gel no Molde F1',
  'Técnica ágil com acabamento espelhado, ideal para formatos amendoado, bailarina ou quadrado.',
  TRUE,
  'services/6/d7dc24cc-dcde-4a25-9e6d-78d8366ba0f1.jpg',
  'https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/grymzeg5weq0/b/nail-fotos/o/services/6/d7dc24cc-dcde-4a25-9e6d-78d8366ba0f1.jpg'
);
SET @s_moldef1 = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_moldef1, 0, 'APLICACAO',  175.00, 135),
  (@s_moldef1, 1, 'MANUTENCAO', 120.00, 105);

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES (
  'Spa dos Pés com Esmaltação em Gel',
  'Esfoliação suave, hidratação profunda e esmaltação em gel de alta durabilidade para os pés.',
  TRUE,
  'services/7/74f095e7-c490-40e1-809f-a45e6c217232.jpg',
  'https://objectstorage.sa-saopaulo-1.oraclecloud.com/n/grymzeg5weq0/b/nail-fotos/o/services/7/74f095e7-c490-40e1-809f-a45e6c217232.jpg'
);
SET @s_spapes = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_spapes, 0, 'APLICACAO', 105.00, 75);

INSERT INTO nail_services (service_name, service_description, is_active, photo_object_key, photo_url)
VALUES ('Remoção Segura com Hidratação', 'Remoção técnica de alongamento sem agredir a lâmina natural, finalizada com óleo nutritivo.', FALSE, NULL, NULL);
SET @s_remocao_inativo = LAST_INSERT_ID();
INSERT INTO service_options (service_id, display_order, option_kind, price, duration_minutes) VALUES
  (@s_remocao_inativo, 0, 'APLICACAO', 65.00, 45);

-- ============================================================================
-- 3. DATAS RELATIVAS SEGURAS (SEMPRE SEGUNDA A SÁBADO, NUNCA DOMINGO)
-- ============================================================================
-- Futuras (@f1 < @f2 < @f3 < @f4 < @f5)
SET @f1 = DATE_ADD(CURDATE(), INTERVAL IF(DAYOFWEEK(DATE_ADD(CURDATE(), INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @f2 = DATE_ADD(@f1,       INTERVAL IF(DAYOFWEEK(DATE_ADD(@f1,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @f3 = DATE_ADD(@f2,       INTERVAL IF(DAYOFWEEK(DATE_ADD(@f2,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @f4 = DATE_ADD(@f3,       INTERVAL IF(DAYOFWEEK(DATE_ADD(@f3,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @f5 = DATE_ADD(@f4,       INTERVAL IF(DAYOFWEEK(DATE_ADD(@f4,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);

-- Passadas recentes nos últimos 14 dias (@p1 > @p2 > ... > @p10)
SET @p1  = DATE_SUB(CURDATE(), INTERVAL IF(DAYOFWEEK(DATE_SUB(CURDATE(), INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p2  = DATE_SUB(@p1,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p1,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p3  = DATE_SUB(@p2,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p2,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p4  = DATE_SUB(@p3,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p3,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p5  = DATE_SUB(@p4,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p4,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p6  = DATE_SUB(@p5,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p5,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p7  = DATE_SUB(@p6,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p6,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p8  = DATE_SUB(@p7,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p7,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p9  = DATE_SUB(@p8,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p8,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);
SET @p10 = DATE_SUB(@p9,       INTERVAL IF(DAYOFWEEK(DATE_SUB(@p9,       INTERVAL 1 DAY)) = 1, 2, 1) DAY);

-- Mês anterior (para testar seletor de mês no Financeiro e navegação de período no Dashboard)
SET @pm_base = DATE_SUB(DATE_SUB(CURDATE(), INTERVAL (DAYOFMONTH(CURDATE()) - 1) DAY), INTERVAL 8 DAY);
SET @pm1 = DATE_SUB(@pm_base, INTERVAL IF(DAYOFWEEK(@pm_base) = 1, 1, 0) DAY);
SET @pm2 = DATE_SUB(@pm1,     INTERVAL IF(DAYOFWEEK(DATE_SUB(@pm1, INTERVAL 4 DAY)) = 1, 5, 4) DAY);

-- ============================================================================
-- 4. MASSA DE DADOS DEDICADA PARA O USUÁRIO DE ID = 2
-- ============================================================================
-- 4.1 Próximos agendamentos (view=upcoming): 1 CONFIRMED + 2 SCHEDULED
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_fibra,      TIMESTAMP(@f1, '14:00:00'), DATE_ADD(TIMESTAMP(@f1, '14:00:00'), INTERVAL 150 MINUTE), DATE_SUB(NOW(), INTERVAL 3 DAY), NULL, 'Alongamento em Fibra de Vidro', 190.00, 'CONFIRMED'),
  (@u_principal, @s_esmaltacao, TIMESTAMP(@f3, '11:00:00'), DATE_ADD(TIMESTAMP(@f3, '11:00:00'), INTERVAL 60 MINUTE),  DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, 'Esmaltação em Gel',              85.00, 'SCHEDULED'),
  (@u_principal, @s_spapes,     TIMESTAMP(@f5, '17:00:00'), DATE_ADD(TIMESTAMP(@f5, '17:00:00'), INTERVAL 75 MINUTE),  DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, 'Spa dos Pés com Esmaltação em Gel', 105.00, 'SCHEDULED');

-- 4.2 Atendimento passado ainda em aberto (CONFIRMED) para o Admin testar "Concluir" ou "Não compareceu"
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_banho, TIMESTAMP(@p1, '14:00:00'), DATE_ADD(TIMESTAMP(@p1, '14:00:00'), INTERVAL 90 MINUTE), DATE_SUB(TIMESTAMP(@p1, '14:00:00'), INTERVAL 4 DAY), NULL, 'Banho de Gel Natural', 120.00, 'CONFIRMED');

-- 4.3 Atendimentos concluídos (COMPLETED) com receitas correspondentes (revenues)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_fibra, TIMESTAMP(@p2, '11:00:00'), DATE_ADD(TIMESTAMP(@p2, '11:00:00'), INTERVAL 120 MINUTE), DATE_SUB(TIMESTAMP(@p2, '11:00:00'), INTERVAL 5 DAY), NULL, 'Alongamento em Fibra de Vidro', 130.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Alongamento em Fibra de Vidro', DATE_ADD(TIMESTAMP(@p2, '11:00:00'), INTERVAL 120 MINUTE), 145.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_blindagem, TIMESTAMP(@p4, '14:00:00'), DATE_ADD(TIMESTAMP(@p4, '14:00:00'), INTERVAL 75 MINUTE), DATE_SUB(TIMESTAMP(@p4, '14:00:00'), INTERVAL 3 DAY), NULL, 'Blindagem de Unhas Naturais', 95.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Blindagem de Unhas Naturais', DATE_ADD(TIMESTAMP(@p4, '14:00:00'), INTERVAL 75 MINUTE), 95.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_esmaltacao, TIMESTAMP(@p7, '08:00:00'), DATE_ADD(TIMESTAMP(@p7, '08:00:00'), INTERVAL 60 MINUTE), DATE_SUB(TIMESTAMP(@p7, '08:00:00'), INTERVAL 4 DAY), NULL, 'Esmaltação em Gel', 85.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Esmaltação em Gel', DATE_ADD(TIMESTAMP(@p7, '08:00:00'), INTERVAL 60 MINUTE), 85.00);

-- Concluído no mês anterior (aparece ao navegar para o mês anterior no Financeiro)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_moldef1, TIMESTAMP(@pm1, '11:00:00'), DATE_ADD(TIMESTAMP(@pm1, '11:00:00'), INTERVAL 135 MINUTE), DATE_SUB(TIMESTAMP(@pm1, '11:00:00'), INTERVAL 5 DAY), NULL, 'Alongamento em Gel no Molde F1', 175.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Alongamento em Gel no Molde F1', DATE_ADD(TIMESTAMP(@pm1, '11:00:00'), INTERVAL 135 MINUTE), 180.00);

-- 4.4 Cancelado (CANCELLED com cancelled_at preenchido, sem receita)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_nailart, TIMESTAMP(@p5, '17:00:00'), DATE_ADD(TIMESTAMP(@p5, '17:00:00'), INTERVAL 90 MINUTE), DATE_SUB(TIMESTAMP(@p5, '17:00:00'), INTERVAL 4 DAY), DATE_SUB(TIMESTAMP(@p5, '17:00:00'), INTERVAL 6 HOUR), 'Nail Art Minimalista', 110.00, 'CANCELLED');

-- 4.5 Não compareceu (NO_SHOW, sem receita)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_principal, @s_banho, TIMESTAMP(@p8, '14:00:00'), DATE_ADD(TIMESTAMP(@p8, '14:00:00'), INTERVAL 90 MINUTE), DATE_SUB(TIMESTAMP(@p8, '14:00:00'), INTERVAL 3 DAY), NULL, 'Banho de Gel Natural', 120.00, 'NO_SHOW');

-- ============================================================================
-- 5. MASSA DE DADOS DOS DEMAIS CLIENTES (SIMULAÇÃO DE MOVIMENTO DO ESTÚDIO)
-- ============================================================================

-- 5.1 Agendamentos futuros (ocupam parte dos horários para testar disponibilidade)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_camila,  @s_moldef1,    TIMESTAMP(@f1, '08:00:00'), DATE_ADD(TIMESTAMP(@f1, '08:00:00'), INTERVAL 135 MINUTE), DATE_SUB(NOW(), INTERVAL 4 DAY), NULL, 'Alongamento em Gel no Molde F1', 175.00, 'CONFIRMED'),
  (@u_juliana, @s_banho,      TIMESTAMP(@f1, '11:00:00'), DATE_ADD(TIMESTAMP(@f1, '11:00:00'), INTERVAL 90 MINUTE),  DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, 'Banho de Gel Natural',           120.00, 'SCHEDULED'),
  (@u_beatriz, @s_nailart,    TIMESTAMP(@f2, '14:00:00'), DATE_ADD(TIMESTAMP(@f2, '14:00:00'), INTERVAL 90 MINUTE),  DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, 'Nail Art Minimalista',           110.00, 'CONFIRMED'),
  (@u_larissa, @s_blindagem,  TIMESTAMP(@f2, '17:00:00'), DATE_ADD(TIMESTAMP(@f2, '17:00:00'), INTERVAL 75 MINUTE),  DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, 'Blindagem de Unhas Naturais',     95.00, 'SCHEDULED'),
  (@u_camila,  @s_spapes,     TIMESTAMP(@f4, '11:00:00'), DATE_ADD(TIMESTAMP(@f4, '11:00:00'), INTERVAL 75 MINUTE),  DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, 'Spa dos Pés com Esmaltação em Gel', 105.00, 'SCHEDULED');

-- 5.2 Atendimento passado ainda SCHEDULED (pronto para o Admin concluir/cancelar/no-show)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_juliana, @s_esmaltacao, TIMESTAMP(@p1, '08:00:00'), DATE_ADD(TIMESTAMP(@p1, '08:00:00'), INTERVAL 60 MINUTE), DATE_SUB(TIMESTAMP(@p1, '08:00:00'), INTERVAL 3 DAY), NULL, 'Esmaltação em Gel', 85.00, 'SCHEDULED');

-- 5.3 Dia de pico (@p3): 4 atendimentos concluídos (destaque no gráfico do Dashboard)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_camila, @s_fibra, TIMESTAMP(@p3, '08:00:00'), DATE_ADD(TIMESTAMP(@p3, '08:00:00'), INTERVAL 150 MINUTE), DATE_SUB(TIMESTAMP(@p3, '08:00:00'), INTERVAL 5 DAY), NULL, 'Alongamento em Fibra de Vidro', 190.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Alongamento em Fibra de Vidro', DATE_ADD(TIMESTAMP(@p3, '08:00:00'), INTERVAL 150 MINUTE), 205.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_juliana, @s_banho, TIMESTAMP(@p3, '11:00:00'), DATE_ADD(TIMESTAMP(@p3, '11:00:00'), INTERVAL 90 MINUTE), DATE_SUB(TIMESTAMP(@p3, '11:00:00'), INTERVAL 4 DAY), NULL, 'Banho de Gel Natural', 120.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Banho de Gel Natural', DATE_ADD(TIMESTAMP(@p3, '11:00:00'), INTERVAL 90 MINUTE), 120.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_beatriz, @s_nailart, TIMESTAMP(@p3, '14:00:00'), DATE_ADD(TIMESTAMP(@p3, '14:00:00'), INTERVAL 90 MINUTE), DATE_SUB(TIMESTAMP(@p3, '14:00:00'), INTERVAL 3 DAY), NULL, 'Nail Art Minimalista', 110.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Nail Art Minimalista', DATE_ADD(TIMESTAMP(@p3, '14:00:00'), INTERVAL 90 MINUTE), 125.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_larissa, @s_spapes, TIMESTAMP(@p3, '17:00:00'), DATE_ADD(TIMESTAMP(@p3, '17:00:00'), INTERVAL 75 MINUTE), DATE_SUB(TIMESTAMP(@p3, '17:00:00'), INTERVAL 2 DAY), NULL, 'Spa dos Pés com Esmaltação em Gel', 105.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Spa dos Pés com Esmaltação em Gel', DATE_ADD(TIMESTAMP(@p3, '17:00:00'), INTERVAL 75 MINUTE), 105.00);

-- 5.4 Demais atendimentos concluídos nos últimos 14 dias
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_beatriz, @s_moldef1, TIMESTAMP(@p1, '11:00:00'), DATE_ADD(TIMESTAMP(@p1, '11:00:00'), INTERVAL 105 MINUTE), DATE_SUB(TIMESTAMP(@p1, '11:00:00'), INTERVAL 4 DAY), NULL, 'Alongamento em Gel no Molde F1', 120.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Alongamento em Gel no Molde F1', DATE_ADD(TIMESTAMP(@p1, '11:00:00'), INTERVAL 105 MINUTE), 120.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_larissa, @s_esmaltacao, TIMESTAMP(@p2, '17:00:00'), DATE_ADD(TIMESTAMP(@p2, '17:00:00'), INTERVAL 60 MINUTE), DATE_SUB(TIMESTAMP(@p2, '17:00:00'), INTERVAL 3 DAY), NULL, 'Esmaltação em Gel', 85.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Esmaltação em Gel', DATE_ADD(TIMESTAMP(@p2, '17:00:00'), INTERVAL 60 MINUTE), 90.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_camila, @s_blindagem, TIMESTAMP(@p5, '11:00:00'), DATE_ADD(TIMESTAMP(@p5, '11:00:00'), INTERVAL 75 MINUTE), DATE_SUB(TIMESTAMP(@p5, '11:00:00'), INTERVAL 5 DAY), NULL, 'Blindagem de Unhas Naturais', 95.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Blindagem de Unhas Naturais', DATE_ADD(TIMESTAMP(@p5, '11:00:00'), INTERVAL 75 MINUTE), 95.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_juliana, @s_fibra, TIMESTAMP(@p6, '14:00:00'), DATE_ADD(TIMESTAMP(@p6, '14:00:00'), INTERVAL 150 MINUTE), DATE_SUB(TIMESTAMP(@p6, '14:00:00'), INTERVAL 6 DAY), NULL, 'Alongamento em Fibra de Vidro', 190.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Alongamento em Fibra de Vidro', DATE_ADD(TIMESTAMP(@p6, '14:00:00'), INTERVAL 150 MINUTE), 190.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_beatriz, @s_spapes, TIMESTAMP(@p9, '11:00:00'), DATE_ADD(TIMESTAMP(@p9, '11:00:00'), INTERVAL 75 MINUTE), DATE_SUB(TIMESTAMP(@p9, '11:00:00'), INTERVAL 3 DAY), NULL, 'Spa dos Pés com Esmaltação em Gel', 105.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Spa dos Pés com Esmaltação em Gel', DATE_ADD(TIMESTAMP(@p9, '11:00:00'), INTERVAL 75 MINUTE), 115.00);

-- 5.5 Cancelamentos e faltas recentes (para alimentar KPIs e gráficos do Dashboard)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_larissa, @s_banho,      TIMESTAMP(@p4, '08:00:00'), DATE_ADD(TIMESTAMP(@p4, '08:00:00'), INTERVAL 90 MINUTE), DATE_SUB(TIMESTAMP(@p4, '08:00:00'), INTERVAL 4 DAY), DATE_SUB(TIMESTAMP(@p4, '08:00:00'), INTERVAL 12 HOUR), 'Banho de Gel Natural', 120.00, 'CANCELLED'),
  (@u_camila,  @s_esmaltacao, TIMESTAMP(@p6, '08:00:00'), DATE_ADD(TIMESTAMP(@p6, '08:00:00'), INTERVAL 60 MINUTE), DATE_SUB(TIMESTAMP(@p6, '08:00:00'), INTERVAL 3 DAY), DATE_SUB(TIMESTAMP(@p6, '08:00:00'), INTERVAL 8 HOUR),  'Esmaltação em Gel',     85.00, 'CANCELLED'),
  (@u_juliana, @s_nailart,    TIMESTAMP(@p10,'14:00:00'), DATE_ADD(TIMESTAMP(@p10,'14:00:00'), INTERVAL 90 MINUTE), DATE_SUB(TIMESTAMP(@p10,'14:00:00'), INTERVAL 4 DAY), NULL,                                                  'Nail Art Minimalista', 110.00, 'NO_SHOW');

-- 5.6 Histórico do mês anterior (inclui cliente inativa Fernanda Lima para validar preservação de histórico)
INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_fernanda, @s_remocao_inativo, TIMESTAMP(@pm1, '14:00:00'), DATE_ADD(TIMESTAMP(@pm1, '14:00:00'), INTERVAL 45 MINUTE), DATE_SUB(TIMESTAMP(@pm1, '14:00:00'), INTERVAL 3 DAY), NULL, 'Remoção Segura com Hidratação', 65.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Remoção Segura com Hidratação', DATE_ADD(TIMESTAMP(@pm1, '14:00:00'), INTERVAL 45 MINUTE), 65.00);

INSERT INTO appointments (user_id, service_id, start_at, end_at, created_at, cancelled_at, service_name, price, appointment_state) VALUES
  (@u_camila, @s_fibra, TIMESTAMP(@pm2, '08:00:00'), DATE_ADD(TIMESTAMP(@pm2, '08:00:00'), INTERVAL 150 MINUTE), DATE_SUB(TIMESTAMP(@pm2, '08:00:00'), INTERVAL 5 DAY), NULL, 'Alongamento em Fibra de Vidro', 190.00, 'COMPLETED');
INSERT INTO revenues (appointment_id, service_name, completed_at, final_value)
VALUES (LAST_INSERT_ID(), 'Alongamento em Fibra de Vidro', DATE_ADD(TIMESTAMP(@pm2, '08:00:00'), INTERVAL 150 MINUTE), 190.00);

COMMIT;
