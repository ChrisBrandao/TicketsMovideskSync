package com.exemplo.movideskwebhook.controller;

import com.exemplo.movideskwebhook.client.MovideskClient;
import com.exemplo.movideskwebhook.service.TicketTxtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/webhooks/movidesk")
public class MovideskWebhookController {

    private final TicketTxtService ticketTxtService;
    private final MovideskClient movideskClient;
    private final ObjectMapper objectMapper;

    public MovideskWebhookController(
            TicketTxtService ticketTxtService,
            MovideskClient movideskClient,
            ObjectMapper objectMapper
    ) {
        this.ticketTxtService = ticketTxtService;
        this.movideskClient = movideskClient;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public ResponseEntity<TicketTxtService.WebhookResult> receberWebhook(@RequestBody JsonNode payload) throws IOException {
        return ResponseEntity.ok(ticketTxtService.processarWebhook(payload));
    }

    @PostMapping("/por-id")
    public ResponseEntity<TicketTxtService.WebhookResult> testarPorId(@RequestParam @NotBlank String id) throws IOException {
        String json = "{\"ticketId\":\"" + id.replace("\"", "") + "\"}";
        JsonNode node = objectMapper.readTree(json);
        return ResponseEntity.ok(ticketTxtService.processarWebhook(node));
    }

    @PostMapping("/exportar")
    public ResponseEntity<TicketTxtService.ExportResult> exportarTicketsReais() throws IOException {
        return ResponseEntity.ok(ticketTxtService.exportarTicketsReais());
    }

    @GetMapping("/tickets")
    public ResponseEntity<?> listarTicketsSalvos() throws IOException {
        return ResponseEntity.ok(ticketTxtService.listarTicketsSalvos());
    }

    @GetMapping("/debug-ticket")
    public ResponseEntity<JsonNode> debugTicket(@RequestParam @NotBlank String id) {
        JsonNode ticket = movideskClient.buscarTicketPorId(id);
        return ResponseEntity.ok(ticket);
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok(Map.of(
                "online", true,
                "config", ticketTxtService.configPublica(),
                "endpoints", Map.of(
                        "webhook", "POST /webhooks/movidesk",
                        "testarPorId", "POST /webhooks/movidesk/por-id?id=123",
                        "debugTicket", "GET /webhooks/movidesk/debug-ticket?id=123",
                        "exportar", "POST /webhooks/movidesk/exportar",
                        "listarTxt", "GET /webhooks/movidesk/tickets",
                        "listarBanco", "GET /tickets-db"
                )
        ));
    }
}
