-- ============================================================
-- Schema público: tenants, planos e usuários globais
-- ============================================================
CREATE TABLE IF NOT EXISTS public.tenants (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(50) UNIQUE NOT NULL,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    plano VARCHAR(20) NOT NULL DEFAULT 'BASICO',
    status VARCHAR(20) NOT NULL DEFAULT 'ATIVO',
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.usuarios (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES public.tenants(id),
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL DEFAULT 'CLIENTE',
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(tenant_id, email)
);

-- ============================================================
-- Schema por tenant (isolamento de dados)
-- ============================================================
CREATE TABLE IF NOT EXISTS public.servicos (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES public.tenants(id),
    nome VARCHAR(100) NOT NULL,
    descricao TEXT,
    duracao_minutos INTEGER NOT NULL DEFAULT 60,
    preco DECIMAL(10,2) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.profissionais (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES public.tenants(id),
    usuario_id BIGINT REFERENCES public.usuarios(id),
    nome VARCHAR(100) NOT NULL,
    especialidade VARCHAR(100),
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS public.horarios_disponiveis (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES public.tenants(id),
    profissional_id BIGINT NOT NULL REFERENCES public.profissionais(id),
    dia_semana INTEGER NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fim TIME NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS public.agendamentos (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL REFERENCES public.tenants(id),
    cliente_id BIGINT NOT NULL REFERENCES public.usuarios(id),
    profissional_id BIGINT NOT NULL REFERENCES public.profissionais(id),
    servico_id BIGINT NOT NULL REFERENCES public.servicos(id),
    data_hora TIMESTAMP NOT NULL,
    duracao_minutos INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AGENDADO',
    observacoes TEXT,
    criado_em TIMESTAMP NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMP
);

-- Índices de performance multi-tenant
CREATE INDEX IF NOT EXISTS idx_usuarios_tenant ON public.usuarios(tenant_id);
CREATE INDEX IF NOT EXISTS idx_servicos_tenant ON public.servicos(tenant_id);
CREATE INDEX IF NOT EXISTS idx_profissionais_tenant ON public.profissionais(tenant_id);
CREATE INDEX IF NOT EXISTS idx_agendamentos_tenant ON public.agendamentos(tenant_id);
CREATE INDEX IF NOT EXISTS idx_agendamentos_data ON public.agendamentos(data_hora);
CREATE INDEX IF NOT EXISTS idx_agendamentos_profissional ON public.agendamentos(profissional_id, data_hora);

-- Tenant demo
INSERT INTO public.tenants (slug, nome, email, plano) VALUES
    ('salao-bella', 'Salão Bella', 'contato@bellabeauty.com', 'PREMIUM'),
    ('clinica-saude', 'Clínica Saúde+', 'admin@clinicasaude.com', 'BASICO')
ON CONFLICT DO NOTHING;
