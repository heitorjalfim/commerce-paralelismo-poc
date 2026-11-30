package com.origem.relatorio.config;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PoolConfig {

    /** Pool persistente de threads de cálculo (criado uma vez, reaproveitado em todas as requisições). */
    public static final class PoolCalculo implements AutoCloseable {
        private final ExecutorService executor;
        private final int threads;

        PoolCalculo(ExecutorService executor, int threads) {
            this.executor = executor;
            this.threads = threads;
        }

        public ExecutorService executor() {
            return executor;
        }

        public int threads() {
            return threads;
        }

        @Override
        public void close() {
            executor.shutdown();
        }
    }

    @Bean
    public PoolCalculo poolCalculo(@Value("${relatorio.threads:0}") int threadsConfiguradas) {
        int threads = threadsConfiguradas > 0 ? threadsConfiguradas : Runtime.getRuntime().availableProcessors();
        AtomicInteger contador = new AtomicInteger(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads, tarefa -> {
            Thread t = new Thread(tarefa, "calculo-" + contador.getAndIncrement());
            t.setDaemon(true);
            return t;
        });
        return new PoolCalculo(executor, threads);
    }
}
