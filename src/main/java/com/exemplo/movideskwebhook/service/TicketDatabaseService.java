package com.exemplo.movideskwebhook.service;

import com.exemplo.movideskwebhook.model.TicketMovidesk;
import com.exemplo.movideskwebhook.repository.TicketMovideskRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class TicketDatabaseService {

    private final TicketMovideskRepository repository;

    public TicketDatabaseService(TicketMovideskRepository repository) {
        this.repository = repository;
    }

    public TicketMovidesk salvarOuAtualizar(JsonNode ticket) {
        String ticketId = text(ticket, "id");

        if (ticketId == null || ticketId.isBlank()) {
            throw new IllegalArgumentException("Ticket sem ID nao pode ser salvo.");
        }

        TicketMovidesk entity = repository.findByTicketId(ticketId)
                .orElse(new TicketMovidesk());

        entity.setTicketId(ticketId);
        entity.setTitulo(text(ticket, "subject"));
        entity.setTecnicoResponsavel(extrairNomeResponsavel(ticket));
        entity.setEquipeResponsavel(text(ticket, "ownerTeam"));
        entity.setStatus(text(ticket, "status"));
        entity.setJustificativa(text(ticket, "justification"));
        entity.setCategoria(text(ticket, "category"));
        entity.setUrgencia(text(ticket, "urgency"));
        entity.setCriadoEmMovidesk(text(ticket, "createdDate"));
        entity.setAtualizadoEm(LocalDateTime.now());

        return repository.save(entity);
    }

    public boolean deveSalvar(JsonNode ticket) {
        String status = normalizar(text(ticket, "status"));
        String justificativa = normalizar(text(ticket, "justification"));
        String equipe = normalizar(text(ticket, "ownerTeam"));

        boolean qualidadeEmTeste =
                equipe.equals("qualidade")
                        && status.equals("controle de qualidade")
                        && justificativa.contains("em teste");

        boolean desenvolvimentoEmDesenvolvimento =
                equipe.equals("desenvolvimento")
                        && status.equals("desenvolvimento");

        return qualidadeEmTeste || desenvolvimentoEmDesenvolvimento;
    }

    private String extrairNomeResponsavel(JsonNode ticket) {
        JsonNode owner = ticket.get("owner");

        if (owner == null || owner.isNull()) {
            return "Sem responsavel";
        }

        String businessName = text(owner, "businessName");
        if (businessName != null && !businessName.isBlank()) {
            return businessName;
        }

        String personName = text(owner, "personName");
        if (personName != null && !personName.isBlank()) {
            return personName;
        }

        String name = text(owner, "name");
        if (name != null && !name.isBlank()) {
            return name;
        }

        String email = text(owner, "email");
        if (email != null && !email.isBlank()) {
            return email;
        }

        return "Sem responsavel";
    }

    private String text(JsonNode node, String fieldName) {
        if (node == null || node.isNull()) {
            return "";
        }

        JsonNode value = node.get(fieldName);

        if (value == null || value.isNull() || value.isContainerNode()) {
            return "";
        }

        return value.asText();
    }

    private String normalizar(String value) {
        if (value == null) {
            return "";
        }

        return value.trim().toLowerCase(Locale.ROOT);
    }
}
