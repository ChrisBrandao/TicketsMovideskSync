package com.exemplo.movideskwebhook.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;

@Component
public class MovideskClient {

    private final RestClient restClient;
    private final String token;
    private final String baseUrl;

    public MovideskClient(
            @Value("${app.movidesk.token:}") String token,
            @Value("${app.movidesk.base-url}") String baseUrl
    ) {
        this.restClient = RestClient.create();
        this.token = safe(token);
        this.baseUrl = removeTrailingSlash(baseUrl);
    }

    public boolean tokenConfigurado() {
        return token != null && !token.isBlank() && !"COLE_SEU_TOKEN_AQUI".equalsIgnoreCase(token);
    }

    public JsonNode buscarTicketPorId(String id) {
        validarToken();

        String url = UriComponentsBuilder
                .fromUriString(baseUrl + "/tickets")
                .queryParam("token", token)
                .queryParam("id", id)
                .build(false)
                .toUriString();

        return get(url);
    }

    public List<JsonNode> listarTodosTickets(
            String statusMonitorado,
            String extraFilter,
            int pageSize,
            int exportMax
    ) {
        validarToken();

        int safePageSize = pageSize <= 0 ? 100 : pageSize;
        int safeExportMax = exportMax <= 0 ? 1000 : exportMax;

        List<JsonNode> todos = new ArrayList<>();
        int skip = 0;

        while (todos.size() < safeExportMax) {
            int top = Math.min(safePageSize, safeExportMax - todos.size());

            UriComponentsBuilder builder = UriComponentsBuilder
                    .fromUriString(baseUrl + "/tickets")
                    .queryParam("token", token)
                    .queryParam("$top", top)
                    .queryParam("$skip", skip);

            String filter = montarFiltro(statusMonitorado, extraFilter);
            if (!filter.isBlank()) {
                builder.queryParam("$filter", filter);
            }

            JsonNode response = get(builder.build(false).toUriString());
            List<JsonNode> pagina = extrairLista(response);

            if (pagina.isEmpty()) {
                break;
            }

            todos.addAll(pagina);
            skip += pagina.size();

            if (pagina.size() < top) {
                break;
            }
        }

        return todos;
    }

    private String montarFiltro(String statusMonitorado, String extraFilter) {
        String status = safe(statusMonitorado);
        String extra = safe(extraFilter);

        List<String> filtros = new ArrayList<>();

        if (!status.isBlank()) {
            filtros.add("status eq '" + status.replace("'", "''") + "'");
        }

        if (!extra.isBlank()) {
            filtros.add("(" + extra + ")");
        }

        return String.join(" and ", filtros);
    }

    private JsonNode get(String url) {
        return restClient
                .get()
                .uri(url)
                .retrieve()
                .onStatus(
                        status -> status.is4xxClientError() || status.is5xxServerError(),
                        (request, response) -> {
                            throw new IllegalStateException(
                                    "Erro ao consultar Movidesk. HTTP "
                                            + response.getStatusCode().value()
                                            + " "
                                            + response.getStatusText()
                            );
                        }
                )
                .body(JsonNode.class);
    }

    private List<JsonNode> extrairLista(JsonNode response) {
        List<JsonNode> result = new ArrayList<>();

        if (response == null || response.isNull()) {
            return result;
        }

        if (response.isArray()) {
            response.forEach(result::add);
            return result;
        }

        if (response.has("items") && response.get("items").isArray()) {
            response.get("items").forEach(result::add);
            return result;
        }

        if (response.has("value") && response.get("value").isArray()) {
            response.get("value").forEach(result::add);
            return result;
        }

        return result;
    }

    private void validarToken() {
        if (!tokenConfigurado()) {
            throw new IllegalStateException("Token do Movidesk nao configurado. Ajuste app.movidesk.token no application.properties.");
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String removeTrailingSlash(String value) {
        String safeValue = safe(value);
        while (safeValue.endsWith("/")) {
            safeValue = safeValue.substring(0, safeValue.length() - 1);
        }
        return safeValue;
    }
}
