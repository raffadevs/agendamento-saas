package com.rafael.agendamento.service;

import com.rafael.agendamento.dto.AgendamentoDTO.*;
import com.rafael.agendamento.model.*;
import com.rafael.agendamento.repository.TenantRepository;
import com.rafael.agendamento.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TenantService {
    private final TenantRepository tenantRepository;

    @Transactional
    public TenantResponse criar(TenantRequest req) {
        if (tenantRepository.findBySlug(req.getSlug()).isPresent())
            throw new RuntimeException("Slug já em uso: " + req.getSlug());
        Tenant t = new Tenant();
        t.setSlug(req.getSlug()); t.setNome(req.getNome()); t.setEmail(req.getEmail());
        return toResponse(tenantRepository.save(t));
    }

    public List<TenantResponse> listar() {
        return tenantRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    private TenantResponse toResponse(Tenant t) {
        TenantResponse r = new TenantResponse();
        r.setId(t.getId()); r.setSlug(t.getSlug()); r.setNome(t.getNome());
        r.setEmail(t.getEmail()); r.setPlano(t.getPlano().name());
        r.setStatus(t.getStatus().name()); r.setCriadoEm(t.getCriadoEm());
        return r;
    }
}

@Service
@RequiredArgsConstructor
@Slf4j
class ServicoService {
    private final JdbcTemplate jdbc;

    @Cacheable(value = "servicos", key = "#root.target.tenantKey()")
    public List<ServicoResponse> listar() {
        Long tenantId = TenantContext.getTenantId();
        log.info("Buscando serviços do tenant {} no banco", tenantId);
        return jdbc.query(
            "SELECT id, nome, descricao, duracao_minutos, preco, ativo FROM public.servicos WHERE tenant_id = ? AND ativo = true",
            (rs, rn) -> {
                ServicoResponse r = new ServicoResponse();
                r.setId(rs.getLong("id")); r.setNome(rs.getString("nome"));
                r.setDescricao(rs.getString("descricao"));
                r.setDuracaoMinutos(rs.getInt("duracao_minutos"));
                r.setPreco(rs.getBigDecimal("preco")); r.setAtivo(rs.getBoolean("ativo"));
                return r;
            }, tenantId);
    }

    @Transactional
    @CacheEvict(value = "servicos", key = "#root.target.tenantKey()")
    public ServicoResponse criar(ServicoRequest req) {
        Long tenantId = TenantContext.getTenantId();
        Long id = jdbc.queryForObject(
            "INSERT INTO public.servicos (tenant_id, nome, descricao, duracao_minutos, preco) VALUES (?,?,?,?,?) RETURNING id",
            Long.class, tenantId, req.getNome(), req.getDescricao(), req.getDuracaoMinutos(), req.getPreco());
        ServicoResponse r = new ServicoResponse();
        r.setId(id); r.setNome(req.getNome()); r.setDescricao(req.getDescricao());
        r.setDuracaoMinutos(req.getDuracaoMinutos()); r.setPreco(req.getPreco()); r.setAtivo(true);
        return r;
    }

    public String tenantKey() { return "tenant:" + TenantContext.getTenant(); }
}

@Service
@RequiredArgsConstructor
@Slf4j
class AgendamentoService {
    private final JdbcTemplate jdbc;
    private final RedisTemplate<String, Object> redis;

    @Cacheable(value = "disponibilidade", key = "#profissionalId + ':' + #data")
    public DisponibilidadeResponse consultarDisponibilidade(Long profissionalId, LocalDate data) {
        Long tenantId = TenantContext.getTenantId();
        log.info("Consultando disponibilidade no banco para profissional={}, data={}", profissionalId, data);

        int diaSemana = data.getDayOfWeek().getValue() % 7;

        List<LocalTime> horariosBase = jdbc.query(
            "SELECT hora_inicio, hora_fim FROM public.horarios_disponiveis " +
            "WHERE tenant_id = ? AND profissional_id = ? AND dia_semana = ? AND ativo = true",
            (rs, rn) -> {
                List<LocalTime> slots = new ArrayList<>();
                LocalTime inicio = rs.getTime("hora_inicio").toLocalTime();
                LocalTime fim = rs.getTime("hora_fim").toLocalTime();
                LocalTime atual = inicio;
                while (atual.plusMinutes(60).compareTo(fim) <= 0) {
                    slots.add(atual);
                    atual = atual.plusMinutes(60);
                }
                return slots;
            }, tenantId, profissionalId, diaSemana)
            .stream().flatMap(List::stream).collect(Collectors.toList());

        List<LocalTime> ocupados = jdbc.query(
            "SELECT data_hora FROM public.agendamentos " +
            "WHERE tenant_id = ? AND profissional_id = ? AND DATE(data_hora) = ? AND status NOT IN ('CANCELADO','NO_SHOW')",
            (rs, rn) -> rs.getTimestamp("data_hora").toLocalDateTime().toLocalTime(),
            tenantId, profissionalId, java.sql.Date.valueOf(data));

        List<String> disponiveis = horariosBase.stream()
                .filter(h -> !ocupados.contains(h))
                .map(h -> h.format(DateTimeFormatter.ofPattern("HH:mm")))
                .collect(Collectors.toList());

        DisponibilidadeResponse r = new DisponibilidadeResponse();
        r.setProfissionalId(profissionalId);
        r.setData(data.toString());
        r.setHorariosDisponiveis(disponiveis);
        r.setOrigem("DATABASE");
        return r;
    }

    @Transactional
    public AgendamentoResponse agendar(AgendamentoRequest req, Long clienteId) {
        Long tenantId = TenantContext.getTenantId();

        Integer duracao = jdbc.queryForObject(
            "SELECT duracao_minutos FROM public.servicos WHERE id = ? AND tenant_id = ?",
            Integer.class, req.getServicoId(), tenantId);

        boolean conflito = Boolean.TRUE.equals(jdbc.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM public.agendamentos " +
            "WHERE tenant_id = ? AND profissional_id = ? AND data_hora = ? AND status NOT IN ('CANCELADO','NO_SHOW'))",
            Boolean.class, tenantId, req.getProfissionalId(), req.getDataHora()));

        if (conflito) throw new RuntimeException("Horário indisponível para este profissional");

        Long id = jdbc.queryForObject(
            "INSERT INTO public.agendamentos (tenant_id, cliente_id, profissional_id, servico_id, data_hora, duracao_minutos, observacoes) " +
            "VALUES (?,?,?,?,?,?,?) RETURNING id",
            Long.class, tenantId, clienteId, req.getProfissionalId(),
            req.getServicoId(), req.getDataHora(), duracao, req.getObservacoes());

        // Invalida cache de disponibilidade
        String cacheKey = "disponibilidade::" + req.getProfissionalId() + ":" + req.getDataHora().toLocalDate();
        redis.delete(cacheKey);
        log.info("Agendamento criado: id={}, tenant={}", id, TenantContext.getTenant());

        AgendamentoResponse r = new AgendamentoResponse();
        r.setId(id); r.setClienteId(clienteId);
        r.setProfissionalId(req.getProfissionalId()); r.setServicoId(req.getServicoId());
        r.setDataHora(req.getDataHora()); r.setDuracaoMinutos(duracao);
        r.setStatus("AGENDADO"); r.setObservacoes(req.getObservacoes());
        r.setCriadoEm(LocalDateTime.now());
        return r;
    }

    public List<AgendamentoResponse> listarPorTenant() {
        Long tenantId = TenantContext.getTenantId();
        return jdbc.query(
            "SELECT id, cliente_id, profissional_id, servico_id, data_hora, duracao_minutos, status, observacoes, criado_em " +
            "FROM public.agendamentos WHERE tenant_id = ? ORDER BY data_hora DESC",
            (rs, rn) -> {
                AgendamentoResponse r = new AgendamentoResponse();
                r.setId(rs.getLong("id")); r.setClienteId(rs.getLong("cliente_id"));
                r.setProfissionalId(rs.getLong("profissional_id")); r.setServicoId(rs.getLong("servico_id"));
                r.setDataHora(rs.getTimestamp("data_hora").toLocalDateTime());
                r.setDuracaoMinutos(rs.getInt("duracao_minutos")); r.setStatus(rs.getString("status"));
                r.setObservacoes(rs.getString("observacoes"));
                r.setCriadoEm(rs.getTimestamp("criado_em").toLocalDateTime());
                return r;
            }, tenantId);
    }

    @Transactional
    public void cancelar(Long id) {
        Long tenantId = TenantContext.getTenantId();
        jdbc.update("UPDATE public.agendamentos SET status = 'CANCELADO' WHERE id = ? AND tenant_id = ?", id, tenantId);
    }
}
