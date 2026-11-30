package com.origem.commerce.service;

import com.origem.commerce.relatorio.model.RelatorioHistorico;
import com.origem.commerce.relatorio.repository.RelatorioHistoricoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final RelatorioTasks tasks;
    private final RelatorioHistoricoRepository relatorioHistoricoRepository;

    public CompletableFuture<String> gerarRelatorioConsolidado() {
        CompletableFuture<Long> produtosFuture = tasks.contarProdutosDisponiveisAsync();
        CompletableFuture<String> metricasFuture = tasks.processarMetricasVendasAsync();

        return produtosFuture.thenCombine(metricasFuture, (produtos, metricas) -> {
            String consolidado = "total de itens: " + produtos + " | " + metricas;

            RelatorioHistorico historico = RelatorioHistorico.builder()
                    .totalItensDisponiveis(produtos)
                    .resumoMetricas(metricas)
                    .textoConsolidado(consolidado)
                    .geradoEm(Instant.now())
                    .build();

            relatorioHistoricoRepository.save(historico);
            return consolidado;
        });
    }
}