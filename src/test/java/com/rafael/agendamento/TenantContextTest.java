package com.rafael.agendamento;

import com.rafael.agendamento.tenant.TenantContext;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TenantContextTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("Deve armazenar e recuperar o tenant corretamente")
    void deveArmazenarERecuperarTenant() {
        TenantContext.setTenant("salao-bella");
        TenantContext.setTenantId(1L);

        assertEquals("salao-bella", TenantContext.getTenant());
        assertEquals(1L, TenantContext.getTenantId());
    }

    @Test
    @DisplayName("Deve limpar o contexto após clear()")
    void deveLimparContexto() {
        TenantContext.setTenant("clinica-saude");
        TenantContext.setTenantId(2L);
        TenantContext.clear();

        assertNull(TenantContext.getTenant());
        assertNull(TenantContext.getTenantId());
    }

    @Test
    @DisplayName("Tenants diferentes devem ter contextos isolados por thread")
    void deveIsolamentoPorThread() throws InterruptedException {
        TenantContext.setTenant("tenant-a");

        Thread outraThread = new Thread(() -> {
            TenantContext.setTenant("tenant-b");
            assertEquals("tenant-b", TenantContext.getTenant(),
                    "Thread separada deve ter seu próprio contexto de tenant");
            TenantContext.clear();
        });

        outraThread.start();
        outraThread.join();

        assertEquals("tenant-a", TenantContext.getTenant(),
                "Thread principal não deve ser afetada pela thread secundária");
    }

    @Test
    @DisplayName("Contexto vazio deve retornar null")
    void contextoVazioDeveRetornarNull() {
        assertNull(TenantContext.getTenant());
        assertNull(TenantContext.getTenantId());
    }
}
