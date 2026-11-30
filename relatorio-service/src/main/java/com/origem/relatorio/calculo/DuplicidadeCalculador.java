package com.origem.relatorio.calculo;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * Tarefa real do relatório: encontrar possíveis anúncios duplicados no catálogo.
 *
 * Cada produto é comparado com todos os outros (N*(N-1)/2 pares) usando a distância de
 * Levenshtein sobre o nome normalizado. O custo cresce com o quadrado do catálogo, então
 * é uma carga de CPU de verdade, sem sleep nem simulação.
 *
 * As versões sequencial e paralela executam exatamente a mesma função de comparação
 * ({@link #compararLinha}); só muda quem executa cada linha da matriz de pares.
 */
public final class DuplicidadeCalculador {

    /** Linhas por tarefa no modo paralelo: blocos pequenos balanceiam o trabalho entre threads. */
    static final int LINHAS_POR_TAREFA = 8;

    private DuplicidadeCalculador() {
    }

    public record Item(Long id, String nome, Integer estoque) {
    }

    public record Par(Long idA, String nomeA, Long idB, String nomeB, double similaridade) {
    }

    public record Resultado(long paresComparados, List<Par> paresSimilares) {
    }

    /** Ordem determinística: mais parecidos primeiro; empate por ids. */
    private static final Comparator<Par> ORDEM = Comparator
            .comparingDouble(Par::similaridade).reversed()
            .thenComparing(Par::idA, Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(Par::idB, Comparator.nullsFirst(Comparator.naturalOrder()));

    public static Resultado sequencial(List<Item> itens, double limiar) {
        char[][] nomes = normalizar(itens);
        List<Par> encontrados = new ArrayList<>();
        for (int i = 0; i < itens.size(); i++) {
            compararLinha(itens, nomes, i, limiar, encontrados);
        }
        return finalizar(itens.size(), encontrados);
    }

    public static Resultado paralelo(List<Item> itens, double limiar, ExecutorService pool) {
        char[][] nomes = normalizar(itens);
        int total = itens.size();
        List<Future<List<Par>>> tarefas = new ArrayList<>();
        for (int inicio = 0; inicio < total; inicio += LINHAS_POR_TAREFA) {
            final int de = inicio;
            final int ate = Math.min(total, inicio + LINHAS_POR_TAREFA);
            tarefas.add(pool.submit(() -> {
                List<Par> parcial = new ArrayList<>();
                for (int i = de; i < ate; i++) {
                    compararLinha(itens, nomes, i, limiar, parcial);
                }
                return parcial;
            }));
        }
        List<Par> encontrados = new ArrayList<>();
        try {
            for (Future<List<Par>> tarefa : tarefas) {
                encontrados.addAll(tarefa.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Processamento paralelo interrompido", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Falha em uma tarefa paralela", e.getCause());
        }
        return finalizar(total, encontrados);
    }

    private static Resultado finalizar(int total, List<Par> encontrados) {
        encontrados.sort(ORDEM);
        long pares = (long) total * (total - 1) / 2;
        return new Resultado(pares, encontrados);
    }

    /** Compara o item {@code i} com todos os itens seguintes (j > i). */
    static void compararLinha(List<Item> itens, char[][] nomes, int i, double limiar, List<Par> saida) {
        for (int j = i + 1; j < nomes.length; j++) {
            double s = similaridade(nomes[i], nomes[j]);
            if (s >= limiar) {
                Item a = itens.get(i);
                Item b = itens.get(j);
                saida.add(new Par(a.id(), a.nome(), b.id(), b.nome(), arredondar(s)));
            }
        }
    }

    /** 1,0 = textos iguais; 0,0 = totalmente diferentes. */
    static double similaridade(char[] a, char[] b) {
        int maior = Math.max(a.length, b.length);
        if (maior == 0) {
            return 1.0;
        }
        return 1.0 - (double) levenshtein(a, b) / maior;
    }

    static int levenshtein(char[] a, char[] b) {
        int[] anterior = new int[b.length + 1];
        int[] atual = new int[b.length + 1];
        for (int j = 0; j <= b.length; j++) {
            anterior[j] = j;
        }
        for (int i = 1; i <= a.length; i++) {
            atual[0] = i;
            for (int j = 1; j <= b.length; j++) {
                int custo = a[i - 1] == b[j - 1] ? 0 : 1;
                atual[j] = Math.min(Math.min(atual[j - 1] + 1, anterior[j] + 1), anterior[j - 1] + custo);
            }
            int[] troca = anterior;
            anterior = atual;
            atual = troca;
        }
        return anterior[b.length];
    }

    static char[][] normalizar(List<Item> itens) {
        char[][] nomes = new char[itens.size()][];
        for (int i = 0; i < nomes.length; i++) {
            nomes[i] = normalizar(itens.get(i).nome()).toCharArray();
        }
        return nomes;
    }

    static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase().replaceAll("[^a-z0-9]+", " ").trim();
    }

    private static double arredondar(double valor) {
        return Math.round(valor * 10000.0) / 10000.0;
    }
}
