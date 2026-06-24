package com.rafael.agendamento.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.*;

public class AgendamentoDTO {

    @Data
    public static class TenantRequest {
        @NotBlank private String nome;
        @NotBlank @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug deve conter apenas letras minúsculas, números e hífens")
        private String slug;
        @NotBlank @Email private String email;
    }

    @Data
    public static class TenantResponse {
        private Long id;
        private String slug;
        private String nome;
        private String email;
        private String plano;
        private String status;
        private LocalDateTime criadoEm;
    }

    @Data
    public static class RegisterRequest {
        @NotBlank private String nome;
        @NotBlank @Email private String email;
        @NotBlank @Size(min = 6) private String senha;
        private String perfil = "CLIENTE";
    }

    @Data
    public static class LoginRequest {
        @NotBlank private String email;
        @NotBlank private String senha;
    }

    @Data
    public static class LoginResponse {
        private String token;
        private String nome;
        private String email;
        private String perfil;
        private String tenant;
        public LoginResponse(String token, String nome, String email, String perfil, String tenant) {
            this.token = token; this.nome = nome; this.email = email;
            this.perfil = perfil; this.tenant = tenant;
        }
    }

    @Data
    public static class ServicoRequest {
        @NotBlank private String nome;
        private String descricao;
        @NotNull @Min(15) private Integer duracaoMinutos;
        @NotNull @DecimalMin("0.01") private BigDecimal preco;
    }

    @Data
    public static class ServicoResponse {
        private Long id;
        private String nome;
        private String descricao;
        private Integer duracaoMinutos;
        private BigDecimal preco;
        private Boolean ativo;
    }

    @Data
    public static class ProfissionalRequest {
        @NotBlank private String nome;
        private String especialidade;
        private Long usuarioId;
    }

    @Data
    public static class ProfissionalResponse {
        private Long id;
        private String nome;
        private String especialidade;
        private Boolean ativo;
    }

    @Data
    public static class HorarioRequest {
        @NotNull private Long profissionalId;
        @NotNull @Min(0) @Max(6) private Integer diaSemana;
        @NotNull private LocalTime horaInicio;
        @NotNull private LocalTime horaFim;
    }

    @Data
    public static class AgendamentoRequest {
        @NotNull private Long profissionalId;
        @NotNull private Long servicoId;
        @NotNull private LocalDateTime dataHora;
        private String observacoes;
    }

    @Data
    public static class AgendamentoResponse {
        private Long id;
        private Long clienteId;
        private Long profissionalId;
        private Long servicoId;
        private LocalDateTime dataHora;
        private Integer duracaoMinutos;
        private String status;
        private String observacoes;
        private LocalDateTime criadoEm;
    }

    @Data
    public static class DisponibilidadeResponse {
        private Long profissionalId;
        private String data;
        private java.util.List<String> horariosDisponiveis;
        private String origem;
    }
}
