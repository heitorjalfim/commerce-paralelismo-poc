package com.origem.commerce.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final RelatorioTasks tasks;

    public CompletableFuture<String> gerarRelatorioConsolidado() {
        CompletableFuture<Long> produtosFuture = tasks.contarProdutosDisponiveisAsync();
        CompletableFuture<String> metricasFuture = tasks.processarMetricasVendasAsync();
        return produtosFuture.thenCombine(metricasFuture, (produtos, metricas) -> {
            return "total de itens: " + produtos + " | " + metricas;
        });
    }
}