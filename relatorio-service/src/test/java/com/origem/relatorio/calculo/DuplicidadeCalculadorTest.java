package com.origem.relatorio.calculo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;

import com.origem.relatorio.calculo.DuplicidadeCalculador.Item;
import com.origem.relatorio.calculo.DuplicidadeCalculador.Resultado;

class DuplicidadeCalculadorTest {

    @Test
    void detectaAnunciosDuplicadosEIgnoraDiferentes() {
        List<Item> itens = List.of(
                new Item(1L, "Vaso de argila artesanal", 5),
                new Item(2L, "VASO DE ARGILA ARTESANAL", 3),
                new Item(3L, "Cesto de palha trançado", 2));

        Resultado r = DuplicidadeCalculador.sequencial(itens, 0.85);

        assertEquals(3, r.paresComparados());
        assertEquals(1, r.paresSimilares().size());
        assertEquals(1L, r.paresSimilares().get(0).idA());
        assertEquals(2L, r.paresSimilares().get(0).idB());
        assertEquals(1.0, r.paresSimilares().get(0).similaridade());
    }

    @Test
    void ignoraAcentosECaixa() {
        List<Item> itens = List.of(new Item(1L, "Luminária Rústica", 1), new Item(2L, "luminaria rustica", 1));
        assertEquals(1, DuplicidadeCalculador.sequencial(itens, 1.0).paresSimilares().size());
    }

    @Test
    void paraleloProduzExatamenteOMesmoResultadoQueOSequencial() {
        List<Item> itens = CatalogoSintetico.gerar(300, 7);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            Resultado seq = DuplicidadeCalculador.sequencial(itens, 0.85);
            Resultado par = DuplicidadeCalculador.paralelo(itens, 0.85, pool);
            assertEquals(seq, par);
            assertTrue(seq.paresSimilares().size() > 0, "o catálogo sintético deve conter duplicados");
        } finally {
            pool.shutdown();
        }
    }

    @Test
    void catalogoVazioOuUnicoNaoGeraPares() {
        assertEquals(0, DuplicidadeCalculador.sequencial(List.of(), 0.85).paresComparados());
        assertEquals(0, DuplicidadeCalculador.sequencial(List.of(new Item(1L, "A", 1)), 0.85).paresComparados());
    }

    @Test
    void geradorSinteticoEhDeterministico() {
        assertEquals(CatalogoSintetico.gerar(100, 42), CatalogoSintetico.gerar(100, 42));
    }
}
