package com.origem.commerce.service; 

import com.origem.commerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class RelatorioTasks {

    private final ProductRepository productRepository;

    @Async
    public CompletableFuture<Long> contarProdutosDisponiveisAsync() {
        long totalDisponivel = productRepository.somarEstoqueDisponivel();
        return CompletableFuture.completedFuture(totalDisponivel);
    }

    @Async
    public CompletableFuture<String> processarMetricasVendasAsync() {
        return CompletableFuture.completedFuture("metricas de vendas calculadas com sucesso");
    }
}