package com.origem.commerce.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.origem.commerce.model.Product;
import com.origem.commerce.repository.ProductRepository;

@Configuration
@Profile("demo")
public class DemoDataConfig {

    private static final String[] TIPOS = {"Vaso", "Caneca", "Cesto", "Prato", "Boneca", "Bandeja", "Luminaria",
            "Porta-retrato", "Colar", "Tapete", "Almofada", "Escultura"};
    private static final String[] MATERIAIS = {"de argila", "de palha", "de madeira", "de barro", "de algodao",
            "de ceramica", "de fibra de coco", "de renda", "de couro", "de macrame"};
    private static final String[] ESTILOS = {"artesanal", "rustico", "tradicional", "decorativo", "pintado a mao",
            "esculpido", "bordado", "trancado"};
    private static final String[] ORIGENS = {"de Olinda", "do Recife", "de Caruaru", "de Tracunhaem",
            "de Goiana", "de Bezerros", "de Garanhuns", "de Triunfo"};

    /**
     * Com o perfil demo, cria 3 produtos fixos. Para testar o relatório com um catálogo grande,
     * use --app.demo.quantidade=1500 (gera produtos fictícios determinísticos, com alguns anúncios duplicados).
     */
    @Bean
    CommandLineRunner demoProducts(ProductRepository repository,
                                   @Value("${app.demo.quantidade:3}") int quantidade) {
        return args -> {
            if (repository.count() != 0) return;
            List<Product> produtos = new ArrayList<>();
            for (String nome : new String[]{"Vaso de argila", "Caneca artesanal", "Cesto de palha"}) {
                produtos.add(novo(nome, 5));
            }
            Random sorteio = new Random(42);
            List<String> nomes = new ArrayList<>();
            for (int i = 3; i < quantidade; i++) {
                String nome;
                if (i > 10 && sorteio.nextInt(10) == 0) {
                    nome = nomes.get(sorteio.nextInt(nomes.size())).toUpperCase();
                } else {
                    nome = TIPOS[sorteio.nextInt(TIPOS.length)] + " " + MATERIAIS[sorteio.nextInt(MATERIAIS.length)]
                            + " " + ESTILOS[sorteio.nextInt(ESTILOS.length)] + " " + ORIGENS[sorteio.nextInt(ORIGENS.length)];
                }
                nomes.add(nome);
                produtos.add(novo(nome, 5));
            }
            repository.saveAll(produtos);
        };
    }

    private static Product novo(String nome, int estoque) {
        Product product = new Product();
        product.setNome(nome);
        product.setEstoque(estoque);
        return product;
    }
}
