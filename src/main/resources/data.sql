-- 1. USUÁRIOS (Spring Security)
INSERT INTO users (username, password, enabled) VALUES
('melquisedeque@gmail.com', '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('ludmilla@gmail.com',      '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('fred@gmail.com',          '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('victor@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('caue@gmail.com',          '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('rogerio@gmail.com',       '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('mikael@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('murilo@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('felipe@gmail.com',        '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', true),
('nabucodonosor@gmail.com', '$2a$12$otXSj0SovAxN8w49wtjKse.ExE.8OSXQmP1ye8/6RAVs3SYXPnCJ2', false)
ON CONFLICT (username) DO NOTHING;

INSERT INTO authorities (username, authority) VALUES
('melquisedeque@gmail.com', 'ROLE_ADMINISTRADOR'),
('ludmilla@gmail.com',      'ROLE_ADMINISTRADOR'),
('fred@gmail.com',          'ROLE_CORRENTISTA'),
('victor@gmail.com',        'ROLE_CORRENTISTA'),
('caue@gmail.com',          'ROLE_CORRENTISTA'),
('rogerio@gmail.com',       'ROLE_CORRENTISTA'),
('mikael@gmail.com',        'ROLE_CORRENTISTA'),
('murilo@gmail.com',        'ROLE_CORRENTISTA'),
('felipe@gmail.com',        'ROLE_CORRENTISTA'),
('nabucodonosor@gmail.com', 'ROLE_CORRENTISTA')
ON CONFLICT DO NOTHING;

-- 2. CORRENTISTAS (sem senha/bloqueado/role; username agora é FK para users)
INSERT INTO correntista (id, nome, username) VALUES
(1, 'Melquisedeque Vital', 'melquisedeque@gmail.com'),
(2, 'Mariana Ludmilla',    'ludmilla@gmail.com'),
(3, 'Fred',                'fred@gmail.com'),
(4, 'Victor',              'victor@gmail.com'),
(5, 'Cauê',                'caue@gmail.com'),
(6, 'Rogério',             'rogerio@gmail.com'),
(7, 'Mikael',              'mikael@gmail.com'),
(8, 'Murilo',              'murilo@gmail.com'),
(9, 'Felipe',              'felipe@gmail.com'),
(10, 'Nabucodonosor',      'nabucodonosor@gmail.com')
ON CONFLICT (id) DO NOTHING;


-- 3. NATUREZA
INSERT INTO natureza (id, tipo_natureza) VALUES
(1, 'Entrada'),
(2, 'Saida'),
(3, 'Investimento')
ON CONFLICT (id) DO NOTHING;

-- 4. CATEGORIAS
INSERT INTO categoria (id, nome, natureza_id, ativo, ordem) VALUES
-- ENTRADAS (natureza_id = 1)
(1, 'Salário', 1, true, 1),
(2, 'Cashback', 1, true, 2),
(3, 'Resgate Investimento', 1, true, 3),
(4, 'Outras Entradas', 1, true, 4),

-- SAÍDAS (natureza_id = 2)
(5, 'Saúde e Remédios', 2, true, 1),
(6, 'Academia e Personal', 2, true, 2),
(7, 'Carros e Uber', 2, true, 3),
(8, 'Educação e Cursos', 2, true, 4),
(9, 'Lazer e Turismo', 2, true, 5),
(10, 'Condomínio', 2, true, 6),
(11, 'Energia', 2, true, 7),
(12, 'Celular', 2, true, 8),
(13, 'Internet', 2, true, 9),
(14, 'Itens Pessoais', 2, true, 10),
(15, 'Feira', 2, true, 11),
(16, 'Casa', 2, true, 12),
(17, 'Impostos', 2, true, 13),
(18, 'Outros gastos', 2, true, 14),

-- INVESTIMENTOS (natureza_id = 3)
(19, 'Aporte Renda Fixa', 3, true, 1),
(20, 'Aporte Renda Variável', 3, true, 2),
(21, 'Aporte Reserva Emergencia', 3, true, 3),
(22, 'Aporte Previdência', 3, true, 4)
ON CONFLICT (id) DO NOTHING;

-- 5. CONTAS / CARTOES DE CREDITO (escritas à mão)
INSERT INTO conta (dtype, id, numero, descricao, tipo_conta, correntista_id, dia_fechamento, limite_credito) VALUES
('Conta', 1, '1001', 'Conta Principal - Melquisedeque', 'CORRENTE', 1, null, null),
('CartaoDeCredito', 2, '1002', 'Cartão Nubank - Melquisedeque', 'CREDITO', 1, 5, 8000.00),
('Conta', 3, '1003', 'Conta Itaú - Mariana', 'CORRENTE', 2, null, null),
('CartaoDeCredito', 4, '1004', 'Cartão XP Black - Fred', 'CREDITO', 3, 10, 50000.00),
('Conta', 5, '1005', 'Conta Corrente Banco do Brasil - Fred', 'CORRENTE', 3, null, null),
('Conta', 6, '1006', 'Conta Salário - Victor', 'CORRENTE', 4, null, null),
('CartaoDeCredito', 7, '1007', 'Cartão Inter - Cauê', 'CREDITO', 5, 15, 3000.00),
('Conta', 8, '1008', 'Conta Santander - Rogério', 'CORRENTE', 6, null, null),
('Conta', 9, '1009', 'Conta Nubank - Mikael', 'CORRENTE', 7, null, null),
('CartaoDeCredito', 10, '1010', 'Cartão C6 - Murilo', 'CREDITO', 8, 20, 12000.00)
ON CONFLICT (id) DO NOTHING;

-- 6. CONTAS GERADAS: completa até 10 contas para CADA correntista (100 contas no total)
--    generate_series(1, 10) cria k = 1..10 e o CROSS JOIN repete isso para cada correntista.
--    O WHERE pula os k que já são cobertos pelas contas escritas à mão (ids 1..10).
--    Ex.: o Fred já tem 2 contas, então só são gerados k = 3..10 (8 contas).
--    id     = 100 + (correntista - 1) * 10 + k  -> faixa fixa 101..200 (rodar de novo cai no ON CONFLICT)
--    numero = 1000 + id                         -> 1101..1200 (mesmo padrão das contas manuais)
--    k = 3 e k = 7 viram cartões de crédito; o resto é conta corrente.
INSERT INTO conta (dtype, id, numero, descricao, tipo_conta, correntista_id, dia_fechamento, limite_credito)
SELECT
    CASE WHEN k IN (3, 7) THEN 'CartaoDeCredito' ELSE 'Conta' END,
    100 + (c.id - 1) * 10 + k,
    (1000 + 100 + (c.id - 1) * 10 + k)::text,
    (ARRAY['Conta Nubank', 'Conta Itaú', 'Cartão Inter', 'Conta Bradesco', 'Poupança Caixa',
           'Conta Santander', 'Cartão C6', 'Conta Banco do Brasil', 'Conta BTG', 'Conta Sicredi'])[k]
        || ' - ' || c.nome,
    CASE WHEN k IN (3, 7) THEN 'CREDITO' ELSE 'CORRENTE' END,
    c.id,
    CASE WHEN k IN (3, 7) THEN 5 + k ELSE NULL END,
    CASE WHEN k IN (3, 7) THEN 2000.00 + k * 1000 ELSE NULL END
FROM correntista c
CROSS JOIN generate_series(1, 10) AS k
WHERE c.id BETWEEN 1 AND 10
  AND k > (SELECT count(*) FROM conta m WHERE m.correntista_id = c.id AND m.id <= 10)
ON CONFLICT (id) DO NOTHING;

-- 7. TRANSACOES (escritas à mão)
INSERT INTO transacao (id, data, descricao, valor, conta_id, categoria_id) VALUES
-- Transações do Administrador Melquisedeque (Conta 1 e Cartão 2)
(1, '2025-01-05', 'Salário Executivo', 12500.00, 1, 1),
(2, '2025-01-08', 'Supermercado Central', 850.40, 1, 15),
(3, '2025-01-12', 'Aporte Reserva', 2000.00, 1, 21),
(4, '2025-01-15', 'Restaurante Paris', 320.00, 2, 9),

-- Transações da Administradora Mariana (Conta 3)
(5, '2025-01-05', 'Salário Gestão', 11000.00, 3, 1),
(6, '2025-01-10', 'Plano de Saúde', 650.00, 3, 5),
(7, '2025-01-18', 'Curso de Tecnologia', 1200.00, 3, 8),

-- Transações do Fred (Conta 5 e Cartão 4)
(8, '2025-01-02', 'Salário Diretor Tech', 35000.00, 5, 1),
(9, '2025-01-04', 'Projeto Consultoria Internacional', 28000.00, 5, 4),
(10, '2025-01-06', 'Bónus de Performance', 15000.00, 5, 4),
(11, '2025-01-10', 'Aporte Renda Fixa High Yield', 10000.00, 5, 19),
(12, '2025-01-15', 'Aporte Ações B3', 15000.00, 5, 20),
(13, '2025-01-20', 'Jantar de Celebração', 1450.00, 4, 9),
(14, '2025-01-22', 'Posto de Gasolina', 380.00, 4, 7),
(15, '2025-01-25', 'Condomínio de Luxo', 2200.00, 5, 10),

-- Transações dos outros Correntistas
(16, '2025-01-05', 'Salário Dev', 6200.00, 6, 1),
(17, '2025-01-07', 'Feira Quinzenal', 420.00, 6, 15),
(18, '2025-01-05', 'Salário Analista', 4800.00, 8, 1),
(19, '2025-01-12', 'Mensalidade Academia', 180.00, 7, 6),
(20, '2025-01-14', 'Conta de Energia', 290.50, 9, 11),
(21, '2025-01-19', 'Cashback Compras', 125.30, 9, 2),
(22, '2025-01-21', 'Fatura Telemóvel', 110.00, 10, 12)
ON CONFLICT (id) DO NOTHING;

-- 8. TRANSACOES GERADAS DE 2025: completa até 20 transações para CADA conta (2000 transações no total)
--    n = 0..19 escolhe descrição, categoria e valor base nos arrays abaixo (posição n + 1).
--    O WHERE pula os n que já são cobertos pelas transações escritas à mão (ids 1..22).
--    Ex.: a Conta 5 do Fred já tem 6, então só são gerados n = 6..19 (14 transações).
--    id    = 1000 + conta * 20 + n         -> faixa fixa 1020..5019 (sem colidir com 1..22)
--    data  = 03/01/2025 + n * 9 dias        -> espalha de janeiro a junho de 2025
--    valor = base * (1.00 a 1.45)           -> varia de conta para conta, sempre com 2 casas
--    Cartão de crédito não recebe salário: n = 0 e n = 10 viram "Pagamento da Fatura" (Outras Entradas).
INSERT INTO transacao (id, data, descricao, valor, conta_id, categoria_id)
SELECT
    1000 + ct.id * 20 + n,
    DATE '2025-01-03' + (n * 9 + ct.id % 5)::int,   -- date + int (id é bigint, precisa do cast)
    CASE WHEN ct.dtype = 'CartaoDeCredito' AND n IN (0, 10) THEN 'Pagamento da Fatura'
         ELSE (ARRAY['Salário', 'Supermercado', 'Conta de Energia', 'Internet', 'Aporte Reserva Emergência',
                     'Academia', 'Farmácia', 'Uber', 'Condomínio', 'Cashback',
                     'Salário', 'Feira', 'Plano de Celular', 'Restaurante', 'Aporte Tesouro Direto',
                     'Roupas', 'Curso Online', 'Utensílios para Casa', 'Aporte Ações', 'Resgate CDB'])[n + 1]
    END,
    ROUND((ARRAY[5200, 640, 210, 120, 800, 110, 85, 60, 650, 35,
                 5200, 180, 60, 140, 500, 320, 90, 150, 400, 300]::numeric[])[n + 1]
          * (1 + ((ct.id * 7 + n * 3) % 10) / 20.0), 2),
    ct.id,
    CASE WHEN ct.dtype = 'CartaoDeCredito' AND n IN (0, 10) THEN 4
         ELSE (ARRAY[1, 15, 11, 13, 21, 6, 5, 7, 10, 2,
                     1, 15, 12, 9, 19, 14, 8, 16, 20, 3])[n + 1]
    END
FROM conta ct
CROSS JOIN generate_series(0, 19) AS n
WHERE ct.id <= 350 AND ct.numero = (1000 + ct.id)::text   -- só contas criadas pelo data.sql (numero = 1000 + id)
  AND n >= (SELECT count(*) FROM transacao m WHERE m.conta_id = ct.id AND m.id <= 22)
ON CONFLICT (id) DO NOTHING;

-- 9. TRANSACOES GERADAS DE 2026: 20 transações para CADA conta (mais 2000 no total)
--    Mesma lógica do bloco 8, mudando:
--    id    = 100000 + conta * 20 + n        -> faixa fixa 100020..104019 (longe das transações criadas pela tela)
--    data  = 03/01/2026 + n * 17 dias       -> espalha de janeiro a novembro de 2026
--    valor = base * (1.00 a 1.45)           -> variação diferente da de 2025
INSERT INTO transacao (id, data, descricao, valor, conta_id, categoria_id)
SELECT
    100000 + ct.id * 20 + n,
    DATE '2026-01-03' + (n * 17 + ct.id % 5)::int,   -- date + int (id é bigint, precisa do cast)
    CASE WHEN ct.dtype = 'CartaoDeCredito' AND n IN (0, 10) THEN 'Pagamento da Fatura'
         ELSE (ARRAY['Salário', 'Supermercado', 'Conta de Energia', 'Internet', 'Aporte Reserva Emergência',
                     'Academia', 'Farmácia', 'Uber', 'Condomínio', 'Cashback',
                     'Salário', 'Feira', 'Plano de Celular', 'Restaurante', 'Aporte Tesouro Direto',
                     'Roupas', 'Curso Online', 'Utensílios para Casa', 'Aporte Ações', 'Resgate CDB'])[n + 1]
    END,
    ROUND((ARRAY[5200, 640, 210, 120, 800, 110, 85, 60, 650, 35,
                 5200, 180, 60, 140, 500, 320, 90, 150, 400, 300]::numeric[])[n + 1]
          * (1 + ((ct.id * 3 + n * 7) % 10) / 20.0), 2),
    ct.id,
    CASE WHEN ct.dtype = 'CartaoDeCredito' AND n IN (0, 10) THEN 4
         ELSE (ARRAY[1, 15, 11, 13, 21, 6, 5, 7, 10, 2,
                     1, 15, 12, 9, 19, 14, 8, 16, 20, 3])[n + 1]
    END
FROM conta ct
CROSS JOIN generate_series(0, 19) AS n
WHERE ct.id <= 350 AND ct.numero = (1000 + ct.id)::text   -- só contas criadas pelo data.sql (numero = 1000 + id)
ON CONFLICT (id) DO NOTHING;

-- 10. UMA TRANSACAO EM CADA CATEGORIA QUE FICOU SEM NENHUMA, por conta e por ano (2025 e 2026)
--     Cartão de crédito continua sem salário (categoria 1).
--     id    = 200000 + (0 em 2025 | 10000 em 2026) + conta * 30 + categoria -> faixa fixa
--     data  = entre janeiro e novembro do ano; valor = base da categoria * (1.00 a 1.45)
INSERT INTO transacao (id, data, descricao, valor, conta_id, categoria_id)
SELECT
    200000 + (ano - 2025) * 10000 + ct.id * 30 + cat.id,
    make_date(ano, (1 + (cat.id * 5 + ct.id) % 11)::int, (1 + (cat.id * 3 + ct.id) % 28)::int),
    cat.nome,
    ROUND((ARRAY[5200, 35, 300, 450, 85, 110, 60, 90, 140, 650, 210,
                 60, 120, 320, 180, 150, 230, 75, 500, 400, 800, 350]::numeric[])[cat.id]
          * (1 + ((ct.id * 7 + cat.id * 3 + ano) % 10) / 20.0), 2),
    ct.id,
    cat.id
FROM conta ct
CROSS JOIN categoria cat
CROSS JOIN generate_series(2025, 2026) AS ano
WHERE ct.id <= 350 AND ct.numero = (1000 + ct.id)::text   -- só contas criadas pelo data.sql (numero = 1000 + id)
  AND cat.id BETWEEN 1 AND 22
  AND NOT (ct.dtype = 'CartaoDeCredito' AND cat.id = 1)
  AND NOT EXISTS (SELECT 1 FROM transacao t
                  WHERE t.conta_id = ct.id AND t.categoria_id = cat.id
                    AND t.data BETWEEN make_date(ano, 1, 1) AND make_date(ano, 12, 31))
ON CONFLICT (id) DO NOTHING;

-- 11. NENHUM MES VAZIO: 3 transações em cada mês de 2025 e 2026 em que a conta ficou sem nenhuma
--     O extrato abre no mês corrente, então um mês vazio faz a conta parecer sem transação.
--     m = 0..23 é o mês (0 = janeiro de 2025, 23 = dezembro de 2026) e n = 0..2 é a transação do mês.
--     id    = 300000 + conta * 100 + m * 4 + n -> faixa fixa
--     data  = dia 1 ou 2 do mês
--     Cartão de crédito recebe "Pagamento da Fatura" no lugar do salário.
INSERT INTO transacao (id, data, descricao, valor, conta_id, categoria_id)
SELECT
    300000 + ct.id * 100 + m * 4 + n,
    mes.inicio + n / 2,
    CASE WHEN n = 0 AND ct.dtype = 'CartaoDeCredito' THEN 'Pagamento da Fatura'
         ELSE (ARRAY['Salário', 'Supermercado', 'Conta de Energia'])[n + 1]
    END,
    ROUND((ARRAY[3200, 640, 210]::numeric[])[n + 1]
          * (1 + ((ct.id * 7 + m * 3 + n) % 10) / 20.0), 2),
    ct.id,
    CASE WHEN n = 0 AND ct.dtype = 'CartaoDeCredito' THEN 4
         ELSE (ARRAY[1, 15, 11])[n + 1]
    END
FROM conta ct
CROSS JOIN generate_series(0, 23) AS m
CROSS JOIN generate_series(0, 2) AS n
CROSS JOIN LATERAL (SELECT make_date(2025 + m / 12, 1 + m % 12, 1) AS inicio) AS mes
WHERE ct.id <= 350 AND ct.numero = (1000 + ct.id)::text   -- só contas criadas pelo data.sql (numero = 1000 + id)
  AND NOT EXISTS (SELECT 1 FROM transacao t
                  WHERE t.conta_id = ct.id
                    AND t.data >= mes.inicio AND t.data < mes.inicio + INTERVAL '1 month')
ON CONFLICT (id) DO NOTHING;

-- 12. COMENTARIOS
INSERT INTO comentario (id, texto, transacao_id) VALUES
(1, 'Pagamento do salário referente ao mês de Janeiro', 1),
(2, 'Almoço de negócios com clientes', 4),
(3, 'Combustível para viagem de final de semana', 14),
(4, 'Aluguel do escritório executivo', 15),
(5, 'Aporte mensal no Tesouro Selic', 3),
(6, 'Consultoria técnica de desenvolvimento de software', 9),
(7, 'Mensalidade da pós-graduação', 7),
(8, 'Bónus anual de produtividade', 10),
(9, 'Compra de lote de ações ITUB4 e VALE3', 12),
(10, 'Subscrição de serviço de streaming', 21)
ON CONFLICT (id) DO NOTHING;

-- Sincronização das Sequências PostgreSQL
SELECT setval(pg_get_serial_sequence('correntista', 'id'), coalesce(max(id), 1), max(id) IS NOT null) FROM correntista;
SELECT setval(pg_get_serial_sequence('natureza', 'id'), coalesce(max(id), 1), max(id) IS NOT null) FROM natureza;
SELECT setval(pg_get_serial_sequence('categoria', 'id'), coalesce(max(id), 1), max(id) IS NOT null) FROM categoria;
SELECT setval(pg_get_serial_sequence('conta', 'id'), coalesce(max(id), 1), max(id) IS NOT null) FROM conta;
SELECT setval(pg_get_serial_sequence('transacao', 'id'), coalesce(max(id), 1), max(id) IS NOT null) FROM transacao;
SELECT setval(pg_get_serial_sequence('comentario', 'id'), coalesce(max(id), 1), max(id) IS NOT null) FROM comentario;
