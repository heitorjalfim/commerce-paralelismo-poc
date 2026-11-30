package com.origem.relatorio.benchmark;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import com.origem.relatorio.calculo.CatalogoSintetico;
import com.origem.relatorio.calculo.DuplicidadeCalculador;
import com.origem.relatorio.calculo.DuplicidadeCalculador.Item;
import com.origem.relatorio.calculo.DuplicidadeCalculador.Resultado;

/**
 * Benchmark do relatório de duplicidades: MESMA função, MESMOS dados, sequencial x paralelo.
 *
 * Uso: java -cp target/classes com.origem.relatorio.benchmark.BenchmarkCpu [saida.csv] [threads] [repeticoes]
 *
 * Metodologia: aquecimento da JVM; para cada tamanho, N repetições alternando a ordem
 * (sequencial/paralelo) para reduzir viés; mede com System.nanoTime; confere que os dois
 * modos produzem exatamente o mesmo resultado; reporta mediana, mínimo e máximo.
 */
public final class BenchmarkCpu {

    // Tamanhos pequenos (10, 25) mostram o custo fixo do paralelismo; os grandes mostram o ganho.
    private static final int[] TAMANHOS = {10, 25, 50, 250, 1000, 2000};
    private static final double LIMIAR = 0.85;
    private static final long SEMENTE = 42;

    private BenchmarkCpu() {
    }

    public static void main(String[] args) throws Exception {
        Path saida = args.length > 0 && !args[0].isBlank() ? Path.of(args[0]) : null;
        int threads = args.length > 1 ? Integer.parseInt(args[1]) : Runtime.getRuntime().availableProcessors();
        int repeticoes = args.length > 2 ? Integer.parseInt(args[2]) : 5;

        System.out.println("# Benchmark CPU: relatório de duplicidades");
        System.out.println("Máquina: " + Runtime.getRuntime().availableProcessors() + " processadores lógicos; "
                + System.getProperty("os.name") + "; Java " + System.getProperty("java.version")
                + "; threads do pool: " + threads + "; repetições: " + repeticoes + "; limiar: " + LIMIAR
                + "; semente: " + SEMENTE);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            // Aquecimento: deixa o JIT compilar o código antes de medir.
            List<Item> aquecimento = CatalogoSintetico.gerar(400, SEMENTE);
            for (int i = 0; i < 3; i++) {
                DuplicidadeCalculador.sequencial(aquecimento, LIMIAR);
                DuplicidadeCalculador.paralelo(aquecimento, LIMIAR, pool);
            }

            List<String> csv = new ArrayList<>();
            csv.add("produtos;pares;sequencial_ms_mediana;paralelo_ms_mediana;speedup;"
                    + "seq_min;seq_max;par_min;par_max;throughput_seq_pares_s;throughput_par_pares_s;"
                    + "pares_similares;resultados_iguais");
            System.out.println();
            System.out.println("| Produtos | Pares comparados | Sequencial (ms) | Paralelo (ms) | Speedup "
                    + "| Throughput seq. (pares/s) | Throughput par. (pares/s) | Resultados iguais |");
            System.out.println("| ---: | ---: | ---: | ---: | ---: | ---: | ---: | :---: |");

            for (int n : TAMANHOS) {
                List<Item> itens = CatalogoSintetico.gerar(n, SEMENTE);
                double[] seq = new double[repeticoes];
                double[] par = new double[repeticoes];
                boolean iguais = true;
                Resultado ultimo = null;
                for (int r = 0; r < repeticoes; r++) {
                    Resultado rs;
                    Resultado rp;
                    if (r % 2 == 0) {
                        seq[r] = medir(() -> DuplicidadeCalculador.sequencial(itens, LIMIAR));
                        rs = RESULTADO.get();
                        par[r] = medir(() -> DuplicidadeCalculador.paralelo(itens, LIMIAR, pool));
                        rp = RESULTADO.get();
                    } else {
                        par[r] = medir(() -> DuplicidadeCalculador.paralelo(itens, LIMIAR, pool));
                        rp = RESULTADO.get();
                        seq[r] = medir(() -> DuplicidadeCalculador.sequencial(itens, LIMIAR));
                        rs = RESULTADO.get();
                    }
                    iguais &= rs.equals(rp);
                    ultimo = rs;
                }
                double mseq = mediana(seq);
                double mpar = mediana(par);
                long pares = ultimo.paresComparados();
                String linha = String.format(java.util.Locale.ROOT,
                        "| %d | %d | %.1f | %.1f | %.2fx | %.0f | %.0f | %s |",
                        n, pares, mseq, mpar, mseq / mpar, pares / (mseq / 1000.0), pares / (mpar / 1000.0),
                        iguais ? "sim" : "NAO");
                System.out.println(linha);
                csv.add(String.format(java.util.Locale.ROOT, "%d;%d;%.1f;%.1f;%.2f;%.1f;%.1f;%.1f;%.1f;%.0f;%.0f;%d;%s",
                        n, pares, mseq, mpar, mseq / mpar, min(seq), max(seq), min(par), max(par),
                        pares / (mseq / 1000.0), pares / (mpar / 1000.0), ultimo.paresSimilares().size(), iguais));
                if (!iguais) {
                    throw new IllegalStateException("Resultados diferentes entre sequencial e paralelo (n=" + n + ")");
                }
            }
            System.out.println();
            System.out.println("Speedup = mediana sequencial / mediana paralela (>1 = paralelo mais rápido; <1 = mais lento).");
            if (saida != null) {
                Files.createDirectories(saida.toAbsolutePath().getParent());
                Files.write(saida, csv, StandardCharsets.UTF_8);
                System.out.println("CSV salvo em: " + saida);
            }
        } finally {
            pool.shutdown();
        }
    }

    private static final ThreadLocal<Resultado> RESULTADO = new ThreadLocal<>();

    private static double medir(Supplier<Resultado> tarefa) {
        long inicio = System.nanoTime();
        Resultado resultado = tarefa.get();
        double ms = (System.nanoTime() - inicio) / 1_000_000.0;
        RESULTADO.set(resultado);
        return ms;
    }

    private static double mediana(double[] valores) {
        double[] copia = valores.clone();
        Arrays.sort(copia);
        int m = copia.length / 2;
        return copia.length % 2 == 1 ? copia[m] : (copia[m - 1] + copia[m]) / 2.0;
    }

    private static double min(double[] v) {
        return Arrays.stream(v).min().orElse(0);
    }

    private static double max(double[] v) {
        return Arrays.stream(v).max().orElse(0);
    }
}
