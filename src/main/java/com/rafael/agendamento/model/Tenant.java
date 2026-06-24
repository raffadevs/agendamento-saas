package com.rafael.agendamento.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

@Entity
@Table(name = "tenants")
@Data @NoArgsConstructor
public class Tenant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false) private String slug;
    @Column(nullable = false) private String nome;
    @Column(unique = true, nullable = false) private String email;
    @Enumerated(EnumType.STRING) private Plano plano = Plano.BASICO;
    @Enumerated(EnumType.STRING) private Status status = Status.ATIVO;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public enum Plano { BASICO, PROFISSIONAL, PREMIUM }
    public enum Status { ATIVO, SUSPENSO, CANCELADO }
}

@Entity
@Table(name = "usuarios")
@Data @NoArgsConstructor
class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false) private Long tenantId;
    @Column(nullable = false) private String nome;
    @Column(nullable = false) private String email;
    @Column(name = "senha_hash", nullable = false) private String senhaHash;
    @Enumerated(EnumType.STRING) private Perfil perfil = Perfil.CLIENTE;
    private Boolean ativo = true;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public enum Perfil { ADMIN, PROFISSIONAL, CLIENTE }
}

@Entity
@Table(name = "servicos")
@Data @NoArgsConstructor
class Servico {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false) private Long tenantId;
    @Column(nullable = false) private String nome;
    private String descricao;
    @Column(name = "duracao_minutos", nullable = false) private Integer duracaoMinutos = 60;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal preco;
    private Boolean ativo = true;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
}

@Entity
@Table(name = "profissionais")
@Data @NoArgsConstructor
class Profissional {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false) private Long tenantId;
    @Column(name = "usuario_id") private Long usuarioId;
    @Column(nullable = false) private String nome;
    private String especialidade;
    private Boolean ativo = true;
}

@Entity
@Table(name = "horarios_disponiveis")
@Data @NoArgsConstructor
class HorarioDisponivel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false) private Long tenantId;
    @Column(name = "profissional_id", nullable = false) private Long profissionalId;
    @Column(name = "dia_semana", nullable = false) private Integer diaSemana;
    @Column(name = "hora_inicio", nullable = false) private LocalTime horaInicio;
    @Column(name = "hora_fim", nullable = false) private LocalTime horaFim;
    private Boolean ativo = true;
}

@Entity
@Table(name = "agendamentos")
@Data @NoArgsConstructor
class Agendamento {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tenant_id", nullable = false) private Long tenantId;
    @Column(name = "cliente_id", nullable = false) private Long clienteId;
    @Column(name = "profissional_id", nullable = false) private Long profissionalId;
    @Column(name = "servico_id", nullable = false) private Long servicoId;
    @Column(name = "data_hora", nullable = false) private LocalDateTime dataHora;
    @Column(name = "duracao_minutos", nullable = false) private Integer duracaoMinutos;
    @Enumerated(EnumType.STRING) private StatusAgendamento status = StatusAgendamento.AGENDADO;
    private String observacoes;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    @Column(name = "atualizado_em") private LocalDateTime atualizadoEm;
    @PreUpdate public void preUpdate() { this.atualizadoEm = LocalDateTime.now(); }
    public enum StatusAgendamento { AGENDADO, CONFIRMADO, CONCLUIDO, CANCELADO, NO_SHOW }
}
