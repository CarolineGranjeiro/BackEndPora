CREATE DATABASE IF NOT EXISTS inspecao_dormentes;
USE inspecao_dormentes;

CREATE TABLE IF NOT EXISTS usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    email VARCHAR(150) UNIQUE NOT NULL,
    senha VARCHAR(255) NOT NULL,
    perfil VARCHAR(50) NOT NULL,
    token_recuperacao VARCHAR(255) DEFAULT NULL,
    expiracao_token DATETIME(6) DEFAULT NULL
);

CREATE TABLE IF NOT EXISTS catalogo_defeitos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    descricao TEXT,
    codigo_defeito VARCHAR(20) NOT NULL UNIQUE,
    severidade VARCHAR(20) NOT NULL
);

CREATE TABLE IF NOT EXISTS fornecedores (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    cnpj VARCHAR(20) UNIQUE NOT NULL,
    contato VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS contratos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    numero_contrato VARCHAR(50) NOT NULL UNIQUE,
    fornecedor_id INT NOT NULL,
    data_inicio DATE,
    data_fim DATE,
    criado_em DATETIME(6),
    FOREIGN KEY (fornecedor_id) REFERENCES fornecedores(id)
);

CREATE TABLE IF NOT EXISTS localizacoes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patio VARCHAR(100) NOT NULL,
    setor VARCHAR(100) NOT NULL,
    posicao VARCHAR(100) NOT NULL,
    descricao VARCHAR(255),
    criado_em DATETIME(6) NOT NULL,
    CONSTRAINT uk_localizacao_patio_setor_posicao UNIQUE (patio, setor, posicao)
);

CREATE TABLE IF NOT EXISTS lotes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    codigo_lote VARCHAR(50) NOT NULL UNIQUE,
    fornecedor_id INT NOT NULL,
    contrato_id INT NOT NULL,
    data_recebimento DATE,
    criado_em DATETIME(6),
    FOREIGN KEY (fornecedor_id) REFERENCES fornecedores(id),
    FOREIGN KEY (contrato_id) REFERENCES contratos(id)
);

CREATE TABLE IF NOT EXISTS dormentes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    numero_serie VARCHAR(50) NOT NULL UNIQUE,
    codigo_barras VARCHAR(13) NOT NULL UNIQUE,
    tipo_cadastro VARCHAR(20) NOT NULL,
    lote_id INT NOT NULL,
    contrato_id INT NOT NULL,
    localizacao_id INT NOT NULL,
    material VARCHAR(50) NOT NULL,
    descricao VARCHAR(255) NOT NULL,
    tipo_madeira VARCHAR(50),
    classe_madeira VARCHAR(50),
    especie VARCHAR(100),
    comprimento DOUBLE NOT NULL,
    largura DOUBLE NOT NULL,
    altura DOUBLE NOT NULL,
    status VARCHAR(30),
    criado_em DATETIME(6) NOT NULL,
    atualizado_em DATETIME(6) NOT NULL,
    FOREIGN KEY (lote_id) REFERENCES lotes(id),
    FOREIGN KEY (contrato_id) REFERENCES contratos(id),
    FOREIGN KEY (localizacao_id) REFERENCES localizacoes(id)
);

CREATE TABLE IF NOT EXISTS inspecoes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    dormente_id INT NOT NULL,
    usuario_id INT NOT NULL,
    data_inspecao DATETIME(6) NOT NULL,
    quantidade_observada INT NOT NULL,
    status VARCHAR(50) NOT NULL,
    observacoes TEXT,
    criado_em DATETIME(6) NOT NULL,
    FOREIGN KEY (dormente_id) REFERENCES dormentes(id),
    FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
);

CREATE TABLE IF NOT EXISTS detalhes_inspecao (
    id INT AUTO_INCREMENT PRIMARY KEY,
    inspecao_id INT NOT NULL,
    defeito_id INT NOT NULL,
    observacao VARCHAR(255),
    CONSTRAINT uk_inspecao_defeito UNIQUE (inspecao_id, defeito_id),
    FOREIGN KEY (inspecao_id) REFERENCES inspecoes(id),
    FOREIGN KEY (defeito_id) REFERENCES catalogo_defeitos(id)
);

-- TABELA DE HISTÓRICO DE LOGS
CREATE TABLE IF NOT EXISTS historico_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    codigo_atividade VARCHAR(50) NOT NULL UNIQUE,
    usuario_id INT NOT NULL,
    acao VARCHAR(50) NOT NULL,
    entidade VARCHAR(50) NOT NULL,
    entidade_id INT NOT NULL,
    descricao TEXT NOT NULL,
    dados_anteriores JSON,
    dados_novos JSON,
    criado_em DATETIME(6) NOT NULL,

    CONSTRAINT fk_historico_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id),

    INDEX idx_historico_entidade (entidade, entidade_id),
    INDEX idx_historico_criado_em (criado_em)
);

-- TABELAS DE RELATÓRIOS
CREATE TABLE IF NOT EXISTS relatorios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id INT NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    formato VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PROCESSANDO',
    data_inicio DATE,
    data_fim DATE,
    material VARCHAR(50),
    localizacao_id INT,
    graficos_selecionados JSON,
    criado_em DATETIME(6) NOT NULL,
    concluido_em DATETIME(6),

    CONSTRAINT fk_relatorio_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
    CONSTRAINT fk_relatorio_localizacao
        FOREIGN KEY (localizacao_id) REFERENCES localizacoes(id),

    INDEX idx_relatorio_criado_em (criado_em),
    INDEX idx_relatorio_status (status)
);

CREATE TABLE IF NOT EXISTS relatorio_inspecoes (
    id INT AUTO_INCREMENT PRIMARY KEY,
    relatorio_id INT NOT NULL,
    inspecao_id INT NOT NULL,

    CONSTRAINT fk_relatorio_inspecao_relatorio
        FOREIGN KEY (relatorio_id) REFERENCES relatorios(id),
    CONSTRAINT fk_relatorio_inspecao_inspecao
        FOREIGN KEY (inspecao_id) REFERENCES inspecoes(id),

    CONSTRAINT uk_relatorio_inspecao
        UNIQUE (relatorio_id, inspecao_id)
);

-- TABELAS NOVAS: INTEGRAÇÃO COREMOTION / CSV (EAN-13)
CREATE TABLE IF NOT EXISTS importacoes_csv (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nome_arquivo VARCHAR(255) NOT NULL,
    data_importacao DATETIME(6) NOT NULL
        DEFAULT CURRENT_TIMESTAMP(6),
    hash_arquivo CHAR(64) NOT NULL UNIQUE,
    origem VARCHAR(50) NOT NULL DEFAULT 'COREMOTION',
    total_registros INT NOT NULL,
    usuario_id INT NULL,

    CONSTRAINT fk_importacao_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios(id),

    CONSTRAINT chk_importacao_total
        CHECK (total_registros >= 0)
);

CREATE TABLE IF NOT EXISTS registros_leitura (
    id INT AUTO_INCREMENT PRIMARY KEY,
    importacao_id INT NOT NULL,
    dormente_id INT NULL,
    ordem INT NOT NULL,
    codigo_barras VARCHAR(13) NOT NULL,
    dados_adicionais JSON NULL,

    CONSTRAINT fk_leitura_importacao
        FOREIGN KEY (importacao_id)
        REFERENCES importacoes_csv(id),

    CONSTRAINT fk_leitura_dormente
        FOREIGN KEY (dormente_id)
        REFERENCES dormentes(id),

    CONSTRAINT uk_importacao_ordem
        UNIQUE (importacao_id, ordem),

    CONSTRAINT chk_leitura_ordem
        CHECK (ordem > 0),

    INDEX idx_leitura_codigo (codigo_barras)
);