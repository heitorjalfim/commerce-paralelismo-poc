package com.origem.commerce.service;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.util.concurrent.CompletableFuture;

@Service
public class RelatorioTasks {
    @Async
    public CompletableFuture<Long> contarProdutosDisponiveisAsync() {
        try {
            Thread.sleep(150); 
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        long ativos = 1500; 
        return CompletableFuture.completedFuture(ativos);
    }

    @Async
    public CompletableFuture<String> processarMetricasVendasAsync() {
        try {
            Thread.sleep(150); 
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return CompletableFuture.completedFuture("metricas de vendas calculadas com sucesso");
    }

}
