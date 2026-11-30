package com.origem.relatorio.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RelatorioControllerTest {

    @LocalServerPort
    int porta;

    private HttpResponse<String> post(String corpo) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/relatorios/duplicidades"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo)).build();
        return HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void serviceRespondeSaude() throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/relatorios/saude")).build();
        HttpResponse<String> r = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"status\":\"ok\""));
    }

    @Test
    void calculaDuplicidadesEmAmbosOsModos() throws Exception {
        String produtos = "[{\"id\":1,\"nome\":\"Vaso de argila\",\"estoque\":5},"
                + "{\"id\":2,\"nome\":\"VASO DE ARGILA\",\"estoque\":2},"
                + "{\"id\":3,\"nome\":\"Cesto de palha\",\"estoque\":1}]";
        for (String modo : new String[] {"sequencial", "paralelo"}) {
            HttpResponse<String> r = post("{\"modo\":\"" + modo + "\",\"produtos\":" + produtos + "}");
            assertEquals(200, r.statusCode(), r.body());
            assertTrue(r.body().contains("\"modo\":\"" + modo + "\""), r.body());
            assertTrue(r.body().contains("\"paresComparados\":3"), r.body());
            assertTrue(r.body().contains("\"paresSimilares\":1"), r.body());
        }
    }

    @Test
    void rejeitaModoInvalidoEEntradaAusente() throws Exception {
        assertEquals(400, post("{\"modo\":\"xyz\",\"produtos\":[]}").statusCode());
        assertEquals(400, post("{\"modo\":\"paralelo\"}").statusCode());
        assertEquals(400, post("{\"modo\":\"paralelo\",\"limiar\":3,\"produtos\":[]}").statusCode());
    }
}
