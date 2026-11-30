package com.origem.commerce.config;

import com.origem.commerce.model.Product;
import com.origem.commerce.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner initProducts(ProductRepository productRepository) {
        return args -> {
            if (productRepository.count() == 0) {
                Product p1 = new Product();
                p1.setNome("Pintura");
                p1.setEstoque(10);

                Product p2 = new Product();
                p2.setNome("Escultura");
                p2.setEstoque(5);

                Product p3 = new Product();
                p3.setNome("Vaso artesanal");
                p3.setEstoque(8);

                productRepository.saveAll(java.util.List.of(p1, p2, p3));
            }
        };
    }
}