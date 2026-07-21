package com.exemplo.movideskwebhook.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "tickets_movidesk")
public class TicketMovidesk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ticket_id", nullable = false, unique = true, length = 50)
    private String ticketId;

    @Column(name = "titulo", length = 500)
    private String titulo;

    @Column(name = "tecnico_responsavel", length = 200)
    private String tecnicoResponsavel;

    @Column(name = "equipe_responsavel", length = 100)
    private String equipeResponsavel;

    @Column(name = "status", length = 150)
    private String status;

    @Column(name = "justificativa", length = 250)
    private String justificativa;

    @Column(name = "categoria", length = 150)
    private String categoria;

    @Column(name = "urgencia", length = 100)
    private String urgencia;

    @Column(name = "criado_em_movidesk", length = 100)
    private String criadoEmMovidesk;

    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    public Long getId() {
        return id;
    }

    public String getTicketId() {
        return ticketId;
    }

    public void setTicketId(String ticketId) {
        this.ticketId = ticketId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getTecnicoResponsavel() {
        return tecnicoResponsavel;
    }

    public void setTecnicoResponsavel(String tecnicoResponsavel) {
        this.tecnicoResponsavel = tecnicoResponsavel;
    }

    public String getEquipeResponsavel() {
        return equipeResponsavel;
    }

    public void setEquipeResponsavel(String equipeResponsavel) {
        this.equipeResponsavel = equipeResponsavel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public void setJustificativa(String justificativa) {
        this.justificativa = justificativa;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getUrgencia() {
        return urgencia;
    }

    public void setUrgencia(String urgencia) {
        this.urgencia = urgencia;
    }

    public String getCriadoEmMovidesk() {
        return criadoEmMovidesk;
    }

    public void setCriadoEmMovidesk(String criadoEmMovidesk) {
        this.criadoEmMovidesk = criadoEmMovidesk;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(LocalDateTime atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }
}
