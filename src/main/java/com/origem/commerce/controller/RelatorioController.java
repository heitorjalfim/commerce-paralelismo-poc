package com.origem.commerce.controller;

import com.origem.commerce.service.RelatorioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/relatorios")
@RequiredArgsConstructor 
public class RelatorioController {

    private final RelatorioService relatorioService;

    @GetMapping("/paralelo")
    public CompletableFuture<ResponseEntity<String>> obterRelatorioParalelo() {
        return relatorioService.gerarRelatorioConsolidado()
                .thenApply(ResponseEntity::ok);
    }


}