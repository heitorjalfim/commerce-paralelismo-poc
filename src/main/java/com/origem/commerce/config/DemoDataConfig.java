package com.origem.commerce.config;

import com.origem.commerce.model.Product;
import com.origem.commerce.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("demo")
public class DemoDataConfig {
    @Bean
    CommandLineRunner demoProducts(ProductRepository repository) {
        return args -> {
            if (repository.count() != 0) return;
            for (String nome : new String[]{"Vaso de argila", "Caneca artesanal", "Cesto de palha"}) {
                Product product = new Product();
                product.setNome(nome);
                product.setEstoque(5);
                repository.save(product);
            }
        };
    }
}
