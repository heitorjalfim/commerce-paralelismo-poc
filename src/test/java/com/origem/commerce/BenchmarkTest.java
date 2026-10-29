package com.origem.commerce;

import com.origem.commerce.service.RelatorioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CompletableFuture;

@SpringBootTest
public class BenchmarkTest {

    @Autowired
    private RelatorioService relatorioService;

    @Test
    public void testarGanhoDeDesempenho() throws Exception {

        long inicioSeq = System.currentTimeMillis();
        Thread.sleep(250);
        Thread.sleep(250);
        long fimSeq = System.currentTimeMillis();
        long tempoSequencial = fimSeq - inicioSeq;

        long inicioParalelo = System.currentTimeMillis();
        CompletableFuture<String> future = relatorioService.gerarRelatorioConsolidado();
        future.join(); 
        long fimParalelo = System.currentTimeMillis();
        long tempoParalelo = fimParalelo - inicioParalelo;

        System.out.println("AVALIACAO DE DESEMPENHO (BENCHMARK)");
        System.out.println("tempo sequencial: " + tempoSequencial + " ms");
        System.out.println("tempo paralelo: " + tempoParalelo + " ms");
    }
}