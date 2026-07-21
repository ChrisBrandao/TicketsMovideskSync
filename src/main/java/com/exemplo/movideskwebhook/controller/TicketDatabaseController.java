package com.exemplo.movideskwebhook.controller;

import com.exemplo.movideskwebhook.model.TicketMovidesk;
import com.exemplo.movideskwebhook.repository.TicketMovideskRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tickets-db")
public class TicketDatabaseController {

    private final TicketMovideskRepository repository;

    public TicketDatabaseController(TicketMovideskRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<TicketMovidesk>> listarTodos() {
        return ResponseEntity.ok(repository.findAll());
    }

    @GetMapping("/qualidade")
    public ResponseEntity<List<TicketMovidesk>> listarQualidade() {
        return ResponseEntity.ok(repository.findByEquipeResponsavel("Qualidade"));
    }

    @GetMapping("/desenvolvimento")
    public ResponseEntity<List<TicketMovidesk>> listarDesenvolvimento() {
        return ResponseEntity.ok(repository.findByEquipeResponsavel("Desenvolvimento"));
    }

    @GetMapping("/status")
    public ResponseEntity<List<TicketMovidesk>> listarPorStatus(@RequestParam String status) {
        return ResponseEntity.ok(repository.findByStatus(status));
    }
}
