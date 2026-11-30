package com.origem.commerce.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.origem.commerce.controller.ProductUpdateRequest;
import com.origem.commerce.model.Product;
import com.origem.commerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class ProductService {
    private final ProductRepository productRepo;
    private final NotificationService notificationService; 

    @Transactional 
    public void comprar(Long id) {
        Product produto = productRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("produto nao encontrado"));
        if (produto.getEstoque() <= 0) {
            throw new IllegalStateException("produto sem estoque");
        }
        produto.setEstoque(produto.getEstoque() - 1);
        productRepo.save(produto);
        notificationService.enviarNotificacaoVenda(id);
    }

    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return productRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("produto nao encontrado"));
    }

    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return productRepo.findAll();
    }

    @Transactional
    public Product criarProduto(String nome, int estoque) {
        Product produto = new Product(); 
        produto.setNome(nome);
        produto.setEstoque(estoque);
        return productRepo.save(produto);
    }

    @Transactional
    public Product atualizar(Long id, ProductUpdateRequest request) {
        Product produto = productRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));

        produto.setNome(request.nome().trim());
        produto.setEstoque(request.estoque());

        return productRepo.save(produto);
    }
}