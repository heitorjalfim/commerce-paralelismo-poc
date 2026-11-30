package com.origem.commerce.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.origem.commerce.model.Product;
import com.origem.commerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;


@RestController 
@RequiredArgsConstructor 
@RequestMapping("/produtos")
public class CatalogoController {

    private final ProductService productService;

    @GetMapping("/{id}")
    public ResponseEntity<Product> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(productService.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<Product>> listarTodos() {
        return ResponseEntity.ok(productService.findAll());
    }

    @PostMapping
    public ResponseEntity<Product> criar(@RequestBody ProductCreateRequest request) {
        if (request.nome() == null || request.nome().isBlank() || request.estoque() == null || request.estoque() < 0) {
            return ResponseEntity.badRequest().build();
        }
        Product criado = productService.criarProduto(request.nome().trim(), request.estoque());
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Product> atualizar(@PathVariable Long id, @RequestBody ProductUpdateRequest request) {
        Product atualizado = productService.atualizar(id, request);
        return ResponseEntity.ok(atualizado);
    }
    
}
