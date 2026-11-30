package com.origem.commerce;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.origem.commerce.model.Product;
import com.origem.commerce.repository.ProductRepository;
import com.origem.commerce.service.RelatorioIndisponivelException;
import com.origem.commerce.service.RelatorioService;
import com.sun.net.httpserver.HttpServer;

/**
 * Prova a comunicação entre os módulos: o backend lê o catálogo do banco, envia por HTTP ao
 * serviço de relatórios e interpreta a resposta. O serviço é simulado por um servidor HTTP local,
 * então o teste não depende do outro processo. O fluxo com os dois processos reais está em
 * scripts/evidencia.ps1; o benchmark de desempenho está em relatorio-service (BenchmarkCpu).
 */
@SpringBootTest
public class RelatorioClienteTest {

    private static final AtomicReference<String> ultimoCorpo = new AtomicReference<>();
    private static final AtomicBoolean servicoNoAr = new AtomicBoolean(true);
    private static final HttpServer servidorFalso = iniciarServidorFalso();

    private static HttpServer iniciarServidorFalso() {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            s.createContext("/relatorios/duplicidades", troca -> {
                ultimoCorpo.set(new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                if (!servicoNoAr.get()) {
                    troca.sendResponseHeaders(500, -1);
                    troca.close();
                    return;
                }
                byte[] resposta = ("{\"modo\":\"paralelo\",\"threads\":4,\"totalProdutos\":2,\"paresComparados\":1,"
                        + "\"paresSimilares\":1,\"duracaoMs\":7,\"principais\":[]}").getBytes(StandardCharsets.UTF_8);
                troca.getResponseHeaders().add("Content-Type", "application/json");
                troca.sendResponseHeaders(200, resposta.length);
                try (OutputStream out = troca.getResponseBody()) {
                    out.write(resposta);
                }
            });
            s.start();
            return s;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void propriedades(DynamicPropertyRegistry registry) {
        registry.add("relatorio.service.url", () -> "http://127.0.0.1:" + servidorFalso.getAddress().getPort());
    }

    @AfterAll
    static void parar() {
        servidorFalso.stop(0);
    }

    @Autowired
    private RelatorioService relatorioService;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void preparar() {
        servicoNoAr.set(true);
        productRepository.deleteAll();
    }

    @Test
    void enviaCatalogoDoBancoPorHttpEInterpretaARespostaDoServico() {
        Product a = new Product();
        a.setNome("Vaso de argila");
        a.setEstoque(5);
        Product b = new Product();
        b.setNome("VASO DE ARGILA");
        b.setEstoque(2);
        productRepository.save(a);
        productRepository.save(b);

        String texto = relatorioService.gerarRelatorioConsolidado("paralelo");

        assertTrue(ultimoCorpo.get().contains("Vaso de argila"), "o catálogo do banco deve ser enviado ao serviço");
        assertTrue(ultimoCorpo.get().contains("\"modo\":\"paralelo\""));
        assertTrue(texto.contains("possíveis anúncios duplicados: 1"), texto);
        assertTrue(texto.contains("4 threads"), texto);
        assertEquals(7, relatorioService.gerarDuplicidades("paralelo").duracaoMs());
    }

    @Test
    void falhaClaraQuandoOServicoDeRelatoriosFalha() {
        servicoNoAr.set(false);
        assertThrows(RelatorioIndisponivelException.class, () -> relatorioService.gerarDuplicidades("sequencial"));
    }
}
