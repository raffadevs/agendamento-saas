package com.rafael.agendamento.filter;

import com.rafael.agendamento.model.Tenant;
import com.rafael.agendamento.repository.TenantRepository;
import com.rafael.agendamento.tenant.TenantContext;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * TenantFilter resolve o tenant a partir do header X-Tenant-ID.
 * Deve ser executado antes do filtro JWT para que o contexto
 * do tenant já esteja disponível durante a autenticação.
 *
 * Exemplo: X-Tenant-ID: salao-bella
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class TenantFilter extends OncePerRequestFilter {

    private final TenantRepository tenantRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String tenantSlug = request.getHeader("X-Tenant-ID");

        if (tenantSlug != null && !tenantSlug.isBlank()) {
            tenantRepository.findBySlugAndStatus(tenantSlug, Tenant.Status.ATIVO)
                    .ifPresentOrElse(
                            tenant -> {
                                TenantContext.setTenant(tenant.getSlug());
                                TenantContext.setTenantId(tenant.getId());
                                log.debug("Tenant resolvido: {} (id={})", tenant.getSlug(), tenant.getId());
                            },
                            () -> log.warn("Tenant não encontrado ou inativo: {}", tenantSlug)
                    );
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/swagger-ui") ||
               path.startsWith("/api-docs") ||
               path.equals("/api/tenants");
    }
}
