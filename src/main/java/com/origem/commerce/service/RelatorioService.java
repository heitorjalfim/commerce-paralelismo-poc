package com.origem.commerce.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.origem.commerce.model.Product;
import com.origem.commerce.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

/**
 * Módulo analítico. O backend principal NÃO calcula o relatório: lê o catálogo do banco e o
 * envia por HTTP ao relatorio-service (processo separado), que faz o cálculo pesado
 * em modo sequencial ou paralelo.
 */
@Service
@RequiredArgsConstructor
public class RelatorioService {

    private static final Logger log = LoggerFactory.getLogger(RelatorioService.class);

    private final ProductRepository productRepository;
    private final RestClient relatorioRestClient;

    public record ItemCatalogo(Long id, String nome, Integer estoque) {
    }

    public record Requisicao(List<ItemCatalogo> produtos, String modo, Double limiar) {
    }

    public record ParDuplicado(Long idA, String nomeA, Long idB, String nomeB, double similaridade) {
    }

    public record RelatorioDuplicidades(String modo, int threads, int totalProdutos, long paresComparados,
                                        int paresSimilares, long duracaoMs, List<ParDuplicado> principais) {
    }

    public RelatorioDuplicidades gerarDuplicidades(String modo) {
        List<Product> produtos = productRepository.findAll();
        List<ItemCatalogo> itens = produtos.stream()
                .map(p -> new ItemCatalogo(p.getId(), p.getNome(), p.getEstoque())).toList();
        log.info("[backend] chamando relatorio-service: modo={} produtos={}", modo, itens.size());
        try {
            RelatorioDuplicidades resposta = relatorioRestClient.post()
                    .uri("/relatorios/duplicidades")
                    .body(new Requisicao(itens, modo, null))
                    .retrieve()
                    .body(RelatorioDuplicidades.class);
            if (resposta == null) {
                throw new RelatorioIndisponivelException("Resposta vazia do serviço de relatórios", null);
            }
            log.info("[backend] relatorio-service respondeu: modo={} threads={} similares={} duracaoMs={}",
                    resposta.modo(), resposta.threads(), resposta.paresSimilares(), resposta.duracaoMs());
            return resposta;
        } catch (RestClientException e) {
            log.warn("[backend] relatorio-service indisponível: {}", e.getMessage());
            throw new RelatorioIndisponivelException("Serviço de relatórios indisponível: " + e.getMessage(), e);
        }
    }

    public String gerarRelatorioConsolidado(String modo) {
        RelatorioDuplicidades r = gerarDuplicidades(modo);
        return "total de itens: " + r.totalProdutos()
                + " | pares comparados: " + r.paresComparados()
                + " | possíveis anúncios duplicados: " + r.paresSimilares()
                + " | modo: " + r.modo() + " (" + r.threads() + (r.threads() == 1 ? " thread" : " threads") + ")"
                + " | tempo no serviço de relatórios: " + r.duracaoMs() + " ms";
    }
}
