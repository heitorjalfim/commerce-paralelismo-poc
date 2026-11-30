package com.origem.commerce.repository;

import com.origem.commerce.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long>{

    @Query("SELECT COALESCE(SUM(p.estoque), 0) FROM Product p")
    long somarEstoqueDisponivel();
}
