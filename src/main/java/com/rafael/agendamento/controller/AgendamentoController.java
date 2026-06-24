package com.rafael.agendamento.controller;

import com.rafael.agendamento.dto.AgendamentoDTO.*;
import com.rafael.agendamento.service.*;
import com.rafael.agendamento.tenant.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
@Tag(name = "Tenants", description = "Gestão de empresas (multi-tenant)")
class TenantController {
    private final TenantService tenantService;

    @PostMapping
    @Operation(summary = "Cadastrar nova empresa")
    public ResponseEntity<TenantResponse> criar(@Valid @RequestBody TenantRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.criar(req));
    }

    @GetMapping
    @Operation(summary = "Listar todas as empresas")
    public ResponseEntity<List<TenantResponse>> listar() {
        return ResponseEntity.ok(tenantService.listar());
    }
}

@RestController
@RequestMapping("/api/servicos")
@RequiredArgsConstructor
@Tag(name = "Serviços", description = "CRUD de serviços por tenant | Header: X-Tenant-ID")
@SecurityRequirement(name = "bearerAuth")
class ServicoController {
    private final ServicoService servicoService;

    @GetMapping
    @Operation(summary = "Listar serviços do tenant (com cache Redis TTL 30min)")
    public ResponseEntity<List<ServicoResponse>> listar() {
        return ResponseEntity.ok(servicoService.listar());
    }

    @PostMapping
    @Operation(summary = "Criar serviço para o tenant")
    public ResponseEntity<ServicoResponse> criar(@Valid @RequestBody ServicoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicoService.criar(req));
    }
}

@RestController
@RequestMapping("/api/agendamentos")
@RequiredArgsConstructor
@Tag(name = "Agendamentos", description = "Agendamentos com verificação de disponibilidade em Redis")
@SecurityRequirement(name = "bearerAuth")
class AgendamentoController {
    private final AgendamentoService agendamentoService;

    @GetMapping("/disponibilidade")
    @Operation(
        summary = "Consultar disponibilidade (cache Redis TTL 2min)",
        description = "Retorna os horários disponíveis de um profissional em uma data. Resultado cacheado no Redis."
    )
    public ResponseEntity<DisponibilidadeResponse> disponibilidade(
            @RequestParam Long profissionalId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return ResponseEntity.ok(agendamentoService.consultarDisponibilidade(profissionalId, data));
    }

    @PostMapping
    @Operation(summary = "Realizar agendamento com validação de conflito")
    public ResponseEntity<AgendamentoResponse> agendar(@Valid @RequestBody AgendamentoRequest req) {
        Long clienteId = 1L; // Resolvido via JWT em produção
        return ResponseEntity.status(HttpStatus.CREATED).body(agendamentoService.agendar(req, clienteId));
    }

    @GetMapping
    @Operation(summary = "Listar agendamentos do tenant")
    public ResponseEntity<List<AgendamentoResponse>> listar() {
        return ResponseEntity.ok(agendamentoService.listarPorTenant());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancelar agendamento")
    public ResponseEntity<Void> cancelar(@PathVariable Long id) {
        agendamentoService.cancelar(id);
        return ResponseEntity.noContent().build();
    }
}
