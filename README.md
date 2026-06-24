# 📅 Agendamento SaaS — Plataforma Multi-tenant com Redis

Plataforma SaaS de agendamentos onde múltiplos negócios (salões, clínicas, consultórios) compartilham a mesma infraestrutura com **isolamento total de dados por tenant**. Implementa multi-tenancy via ThreadLocal, cache Redis por tenant, JWT com claims de tenant e controle de disponibilidade de profissionais.

---

## 🏗️ Arquitetura Multi-tenant

```
Requisição HTTP
  │
  ├── Header: X-Tenant-ID: salao-bella
  │
  ▼
TenantFilter (OncePerRequestFilter)
  │   └── Resolve tenant do header
  │   └── Salva no TenantContext (ThreadLocal)
  │
  ▼
JwtFilter
  │   └── Valida token JWT
  │   └── Extrai perfil (ADMIN/PROFISSIONAL/CLIENTE)
  │
  ▼
Controller → Service
  │   └── TenantContext.getTenantId()
  │   └── Todas as queries filtram por tenant_id
  │
  ▼
Redis Cache (por tenant)
  │   └── Key: "servicos::tenant:salao-bella"
  │   └── TTL: 30 minutos (serviços) / 2 minutos (disponibilidade)
  │
  ▼
PostgreSQL
    └── Tabela única com coluna tenant_id
    └── Índices: idx_agendamentos_tenant, idx_servicos_tenant
```

---

## 🚀 Tecnologias

| Tecnologia | Uso |
|---|---|
| Java 17 | Linguagem |
| Spring Boot 3.2 | Framework |
| Spring Security + JWT | Auth com claims de tenant |
| ThreadLocal | Isolamento de tenant por requisição |
| Redis | Cache por tenant (TTL configurável) |
| Spring Batch | Relatórios periódicos por tenant |
| PostgreSQL 15 | Banco compartilhado com isolamento por tenant_id |
| Docker + Docker Compose | Containerização |
| JUnit 5 | Testes de isolamento de tenant |

---

## 📋 Funcionalidades

- ✅ Multi-tenancy com isolamento por ThreadLocal (sem dados vazando entre tenants)
- ✅ Registro de tenants (empresas) com slug único
- ✅ JWT com claims de tenant e perfil embutidos
- ✅ Cache Redis por tenant (chave: `tenant:{slug}`)
- ✅ CRUD de serviços isolado por tenant
- ✅ Cadastro de profissionais e horários disponíveis
- ✅ Consulta de disponibilidade com cache Redis (TTL 2min)
- ✅ Verificação de conflito de horário antes do agendamento
- ✅ Invalidação automática do cache ao criar agendamento
- ✅ Cancelamento de agendamento
- ✅ Testes unitários de isolamento de tenant por ThreadLocal

---

## ▶️ Como executar

```bash
git clone https://github.com/raffadevs/agendamento-saas.git
cd agendamento-saas
docker-compose up --build
```

Acesse: **http://localhost:8080/swagger-ui.html**

---

## 🔁 Como usar (fluxo completo)

### 1. Cadastrar um tenant
```http
POST /api/tenants
{
  "nome": "Salão Bella",
  "slug": "salao-bella",
  "email": "contato@bella.com"
}
```

### 2. Todas as próximas requisições incluem o header:
```
X-Tenant-ID: salao-bella
Authorization: Bearer {token}
```

### 3. Consultar disponibilidade (cacheado no Redis)
```http
GET /api/agendamentos/disponibilidade?profissionalId=1&data=2025-06-20
```

**Resposta:**
```json
{
  "profissionalId": 1,
  "data": "2025-06-20",
  "horariosDisponiveis": ["09:00", "10:00", "14:00", "15:00"],
  "origem": "DATABASE"
}
```
Na segunda consulta: `"origem": "REDIS_CACHE"`

### 4. Realizar agendamento
```http
POST /api/agendamentos
{
  "profissionalId": 1,
  "servicoId": 1,
  "dataHora": "2025-06-20T09:00:00",
  "observacoes": "Primeira visita"
}
```

---

## 🗂️ Estrutura

```
src/main/java/com/rafael/agendamento/
├── tenant/
│   └── TenantContext.java         ← ThreadLocal isolamento
├── filter/
│   └── TenantFilter.java          ← Resolve tenant do header
├── security/
│   └── SecurityConfig.java        ← JWT com claims de tenant
├── model/
│   └── Tenant.java + demais       ← Todos com tenant_id
├── service/
│   └── AgendamentoService.java    ← Redis @Cacheable por tenant
└── controller/
    └── AgendamentoController.java
```

---

## 👤 Autor

**Rafael Martins** — Desenvolvedor Backend Java  
[Workana](https://www.workana.com) | [GitHub](https://github.com/raffadevs)
