package com.origem.commerce.controller;

import com.origem.commerce.model.Product;
import com.origem.commerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
public class ProductQueryController {
    private final ProductRepository repository;

    @GetMapping
    public List<Product> listar() {
        return repository.findAll();
    }
}
