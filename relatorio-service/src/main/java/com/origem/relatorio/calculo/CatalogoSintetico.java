package com.origem.relatorio.calculo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.origem.relatorio.calculo.DuplicidadeCalculador.Item;

/**
 * Gera um catálogo fictício e determinístico (semente fixa) para o benchmark.
 * Nomes de artesanato com variações; alguns anúncios são cópias levemente alteradas
 * de outros, para que o relatório encontre duplicados de verdade.
 */
public final class CatalogoSintetico {

    private static final String[] TIPOS = {"Vaso", "Caneca", "Cesto", "Prato", "Boneca", "Bandeja", "Luminaria",
            "Porta-retrato", "Colar", "Tapete", "Almofada", "Escultura"};
    private static final String[] MATERIAIS = {"de argila", "de palha", "de madeira", "de barro", "de algodao",
            "de ceramica", "de fibra de coco", "de renda", "de couro", "de macrame"};
    private static final String[] ESTILOS = {"artesanal", "rustico", "tradicional", "decorativo", "pintado a mao",
            "esculpido", "bordado", "trancado"};
    private static final String[] ORIGENS = {"de Olinda", "do Recife", "de Caruaru", "de Tracunhaem",
            "de Goiana", "de Bezerros", "de Garanhuns", "de Triunfo"};

    private CatalogoSintetico() {
    }

    public static List<Item> gerar(int quantidade, long semente) {
        Random sorteio = new Random(semente);
        List<Item> itens = new ArrayList<>(quantidade);
        for (int i = 0; i < quantidade; i++) {
            String nome;
            if (i > 10 && sorteio.nextInt(10) == 0) {
                nome = variar(itens.get(sorteio.nextInt(i)).nome(), sorteio);
            } else {
                nome = TIPOS[sorteio.nextInt(TIPOS.length)] + " " + MATERIAIS[sorteio.nextInt(MATERIAIS.length)]
                        + " " + ESTILOS[sorteio.nextInt(ESTILOS.length)] + " " + ORIGENS[sorteio.nextInt(ORIGENS.length)];
            }
            itens.add(new Item((long) (i + 1), nome, 1 + sorteio.nextInt(20)));
        }
        return itens;
    }

    private static String variar(String nome, Random sorteio) {
        switch (sorteio.nextInt(3)) {
            case 0:
                return nome.toUpperCase();
            case 1:
                return nome + " 2";
            default:
                return nome.replace("a", "a ").trim();
        }
    }
}
