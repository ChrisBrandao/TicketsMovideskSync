package com.exemplo.movideskwebhook.service;

import com.exemplo.movideskwebhook.client.MovideskClient;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class TicketTxtService {

    private final MovideskClient movideskClient;
    private final TicketDatabaseService ticketDatabaseService;

    private final String monitoredStatus;
    private final String monitoredBacklog;
    private final String extraFilter;

    private final int exportTop;
    private final int exportPageSize;
    private final int exportMax;

    private final boolean overwriteOutput;
    private final Path outputFile;

    public TicketTxtService(
            MovideskClient movideskClient,
            TicketDatabaseService ticketDatabaseService,
            @Value("${app.monitored-status}") String monitoredStatus,
            @Value("${app.monitored-backlog}") String monitoredBacklog,
            @Value("${app.movidesk.extra-filter}") String extraFilter,
            @Value("${app.export-top}") int exportTop,
            @Value("${app.export-page-size:100}") int exportPageSize,
            @Value("${app.export-max:1000}") int exportMax,
            @Value("${app.output-overwrite:true}") boolean overwriteOutput,
            @Value("${app.output-file}") String outputFile
    ) {
        this.movideskClient = movideskClient;
        this.ticketDatabaseService = ticketDatabaseService;
        this.monitoredStatus = safe(monitoredStatus);
        this.monitoredBacklog = safe(monitoredBacklog);
        this.extraFilter = safe(extraFilter);
        this.exportTop = exportTop;
        this.exportPageSize = exportPageSize;
        this.exportMax = exportMax;
        this.overwriteOutput = overwriteOutput;
        this.outputFile = Path.of(outputFile);
    }

    public WebhookResult processarWebhook(JsonNode payload) throws IOException {
        String ticketId = extrairTicketId(payload);

        if (ticketId == null || ticketId.isBlank()) {
            return WebhookResult.ignorado("Payload recebido, mas nao encontrei o ID do ticket.");
        }

        JsonNode ticketReal = movideskClient.buscarTicketPorId(ticketId);
        return processarTicketReal(ticketReal, "webhook");
    }

    public ExportResult exportarTicketsReais() throws IOException {
        if (overwriteOutput) {
            apagarArquivoAnterior();
        }

        List<JsonNode> tickets = movideskClient.listarTodosTickets(
                monitoredStatus,
                extraFilter,
                exportPageSize,
                exportMax
        );

        int analisados = 0;
        int salvos = 0;
        List<String> idsSalvos = new ArrayList<>();

        for (JsonNode ticket : tickets) {
            analisados++;

            WebhookResult result = processarTicketReal(ticket, "exportacao");

            if (result.salvo()) {
                salvos++;
                idsSalvos.add(result.ticketId());
            }
        }

        return new ExportResult(
                analisados,
                salvos,
                idsSalvos,
                outputFile.toString(),
                "Exportacao finalizada. Tickets filtrados foram salvos no banco SQL e no TXT."
        );
    }

    private WebhookResult processarTicketReal(JsonNode ticket, String origem) throws IOException {
        String ticketId = text(ticket, "id");
        String titulo = firstNonBlank(text(ticket, "subject"), text(ticket, "title"), "Sem titulo");
        String status = text(ticket, "status");
        String cliente = extrairNomeCliente(ticket);
        String responsavel = extrairNomeResponsavel(ticket);
        String backlog = extrairBacklog(ticket);
        String ultimaAtualizacao = firstNonBlank(text(ticket, "lastUpdate"), text(ticket, "updatedDate"), "");

        if (ticketId == null || ticketId.isBlank()) {
            return WebhookResult.ignorado("Movidesk retornou ticket sem ID.");
        }

        /*
         * Filtros opcionais antigos via application.properties.
         * Pode deixar app.monitored-status e app.monitored-backlog vazios.
         * O filtro principal esta no TicketDatabaseService:
         * - Qualidade em teste
         * - Desenvolvimento em desenvolvimento
         */
        if (!monitoredStatus.isBlank() && !equalsNormalizado(status, monitoredStatus)) {
            return WebhookResult.ignorado(
                    "Ticket " + ticketId
                            + " ignorado. Status real: '" + status
                            + "'. Monitorado: '" + monitoredStatus + "'."
            );
        }

        if (!monitoredBacklog.isBlank()
                && !contemNormalizado(backlog, monitoredBacklog)
                && !contemNormalizado(ticket.toString(), monitoredBacklog)) {
            return WebhookResult.ignorado(
                    "Ticket " + ticketId
                            + " ignorado. Backlog/fila nao bateu com '"
                            + monitoredBacklog
                            + "'. Backlog detectado: '"
                            + backlog
                            + "'."
            );
        }

        if (!ticketDatabaseService.deveSalvar(ticket)) {
            return WebhookResult.ignorado(
                    "Ticket " + ticketId
                            + " ignorado. Nao pertence aos filtros de Qualidade em teste ou Desenvolvimento."
            );
        }

        ticketDatabaseService.salvarOuAtualizar(ticket);

        // Mantem o TXT no padrao: TICKET | TITULO | TECNICO_RESPONSAVEL
        salvarLinha(ticketId, titulo, status, cliente, responsavel, backlog, ultimaAtualizacao, origem);

        return WebhookResult.salvo(
                ticketId,
                titulo,
                status,
                cliente,
                responsavel,
                backlog,
                outputFile.toString()
        );
    }

    public List<String> listarTicketsSalvos() throws IOException {
        if (!Files.exists(outputFile)) {
            return List.of();
        }

        return Files.readAllLines(outputFile, StandardCharsets.UTF_8);
    }

    public Map<String, Object> configPublica() {
        return Map.of(
                "tokenConfigurado", movideskClient.tokenConfigurado(),
                "statusMonitorado", monitoredStatus.isBlank() ? "sem filtro local" : monitoredStatus,
                "backlogMonitorado", monitoredBacklog.isBlank() ? "sem filtro local" : monitoredBacklog,
                "extraFilter", extraFilter.isBlank() ? "sem filtro extra" : extraFilter,
                "arquivo", outputFile.toString(),
                "exportTopLegado", exportTop,
                "exportPageSize", exportPageSize,
                "exportMax", exportMax,
                "sobrescreveArquivo", overwriteOutput,
                "filtroBanco", "Qualidade em teste OU Desenvolvimento em desenvolvimento"
        );
    }

    private synchronized void apagarArquivoAnterior() throws IOException {
        Path parent = outputFile.getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        Files.deleteIfExists(outputFile);
    }

    private synchronized void salvarLinha(
            String ticketId,
            String titulo,
            String status,
            String cliente,
            String responsavel,
            String backlog,
            String ultimaAtualizacao,
            String origem
    ) throws IOException {
        Path parent = outputFile.getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        if (!Files.exists(outputFile)) {
            Files.writeString(
                    outputFile,
                    "TICKET | TITULO | TECNICO_RESPONSAVEL"
                            + System.lineSeparator()
                            + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        }

        String linha = String.format(
                "%s | %s | %s%n%n",
                limpar(ticketId),
                limpar(titulo),
                limpar(responsavel)
        );

        Files.writeString(
                outputFile,
                linha,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        );
    }

    private String extrairTicketId(JsonNode payload) {
        String direct = firstNonBlank(
                text(payload, "ticketId"),
                text(payload, "ticketID"),
                text(payload, "id"),
                text(payload, "Id"),
                text(payload, "codigo"),
                text(payload, "code")
        );

        if (direct != null && !direct.isBlank()) {
            return direct;
        }

        return procurarCampoRecursivo(
                payload,
                List.of("ticketId", "ticketID", "id", "Id", "codigo", "code")
        );
    }

    private String extrairNomeResponsavel(JsonNode ticket) {
        JsonNode owner = ticket.get("owner");

        if (owner == null || owner.isNull()) {
            return "Sem responsavel";
        }

        return firstNonBlank(
                text(owner, "businessName"),
                text(owner, "personName"),
                text(owner, "name"),
                text(owner, "email"),
                "Sem responsavel"
        );
    }

    private String extrairNomeCliente(JsonNode ticket) {
        JsonNode clients = ticket.get("clients");

        if (clients != null && clients.isArray() && clients.size() > 0) {
            JsonNode client = clients.get(0);

            return firstNonBlank(
                    text(client, "businessName"),
                    text(client, "personName"),
                    text(client, "name"),
                    text(client, "email"),
                    "Sem cliente"
            );
        }

        JsonNode client = ticket.get("client");

        if (client != null && client.isObject()) {
            return firstNonBlank(
                    text(client, "businessName"),
                    text(client, "personName"),
                    text(client, "name"),
                    text(client, "email"),
                    "Sem cliente"
            );
        }

        return "Sem cliente";
    }

    private String extrairBacklog(JsonNode ticket) {
        List<String> parts = new ArrayList<>();

        add(parts, text(ticket, "serviceFirstLevel"));
        add(parts, text(ticket, "serviceSecondLevel"));
        add(parts, text(ticket, "serviceThirdLevel"));
        add(parts, text(ticket, "category"));
        add(parts, text(ticket, "justification"));
        add(parts, text(ticket, "ownerTeam"));

        JsonNode serviceFull = ticket.get("serviceFull");

        if (serviceFull != null && serviceFull.isArray()) {
            for (JsonNode service : serviceFull) {
                if (service.isTextual()) {
                    add(parts, service.asText());
                }
            }
        }

        JsonNode tags = ticket.get("tags");

        if (tags != null && tags.isArray()) {
            for (JsonNode tag : tags) {
                if (tag.isTextual()) {
                    add(parts, tag.asText());
                } else {
                    add(parts, firstNonBlank(text(tag, "tag"), text(tag, "name"), text(tag, "label")));
                }
            }
        }

        return parts.isEmpty() ? "Nao identificado" : String.join(" > ", parts);
    }

    private void add(List<String> parts, String value) {
        if (value != null
                && !value.isBlank()
                && parts.stream().noneMatch(p -> p.equalsIgnoreCase(value.trim()))) {
            parts.add(value.trim());
        }
    }

    private String text(JsonNode node, String fieldName) {
        if (node == null || node.isNull()) {
            return null;
        }

        JsonNode value = node.get(fieldName);

        if (value == null || value.isNull() || value.isContainerNode()) {
            return null;
        }

        return value.asText();
    }

    private String procurarCampoRecursivo(JsonNode node, List<String> fieldNames) {
        if (node == null || node.isNull()) {
            return null;
        }

        if (node.isObject()) {
            for (String fieldName : fieldNames) {
                String value = text(node, fieldName);

                if (value != null && !value.isBlank()) {
                    return value;
                }
            }

            Iterator<JsonNode> children = node.elements();

            while (children.hasNext()) {
                String result = procurarCampoRecursivo(children.next(), fieldNames);

                if (result != null && !result.isBlank()) {
                    return result;
                }
            }
        }

        if (node.isArray()) {
            for (JsonNode item : node) {
                String result = procurarCampoRecursivo(item, fieldNames);

                if (result != null && !result.isBlank()) {
                    return result;
                }
            }
        }

        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }

        return null;
    }

    private boolean equalsNormalizado(String a, String b) {
        return normalizar(a).equals(normalizar(b));
    }

    private boolean contemNormalizado(String fullText, String piece) {
        return normalizar(fullText).contains(normalizar(piece));
    }

    private String normalizar(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private String limpar(String value) {
        return value == null
                ? ""
                : value.replace("\r", " ")
                .replace("\n", " ")
                .replace("|", "/")
                .trim();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    public record WebhookResult(
            boolean salvo,
            String mensagem,
            String ticketId,
            String titulo,
            String status,
            String cliente,
            String responsavel,
            String backlog,
            String arquivo
    ) {
        public static WebhookResult ignorado(String mensagem) {
            return new WebhookResult(
                    false,
                    mensagem,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );
        }

        public static WebhookResult salvo(
                String ticketId,
                String titulo,
                String status,
                String cliente,
                String responsavel,
                String backlog,
                String arquivo
        ) {
            return new WebhookResult(
                    true,
                    "Ticket real salvo no banco SQL e no TXT.",
                    ticketId,
                    titulo,
                    status,
                    cliente,
                    responsavel,
                    backlog,
                    arquivo
            );
        }
    }

    public record ExportResult(
            int ticketsAnalisados,
            int ticketsSalvos,
            List<String> idsSalvos,
            String arquivo,
            String mensagem
    ) {
    }
}
