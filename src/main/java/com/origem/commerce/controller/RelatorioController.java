package com.origem.commerce.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.origem.commerce.service.RelatorioIndisponivelException;
import com.origem.commerce.service.RelatorioService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/relatorios")
@RequiredArgsConstructor
public class RelatorioController {

    private final RelatorioService relatorioService;

    /** Texto resumido (usado pelo frontend). Padrão: paralelo. */
    @GetMapping("/paralelo")
    public ResponseEntity<String> obterRelatorio(@RequestParam(defaultValue = "paralelo") String modo) {
        if (!modoValido(modo)) {
            return ResponseEntity.badRequest().body("Modo deve ser 'sequencial' ou 'paralelo'");
        }
        try {
            return ResponseEntity.ok(relatorioService.gerarRelatorioConsolidado(modo));
        } catch (RelatorioIndisponivelException e) {
            return ResponseEntity.status(503).body(e.getMessage());
        }
    }

    /** Resposta completa em JSON, com os pares mais parecidos. */
    @GetMapping("/duplicidades")
    public ResponseEntity<?> duplicidades(@RequestParam(defaultValue = "paralelo") String modo) {
        if (!modoValido(modo)) {
            return ResponseEntity.badRequest().body("Modo deve ser 'sequencial' ou 'paralelo'");
        }
        try {
            return ResponseEntity.ok(relatorioService.gerarDuplicidades(modo));
        } catch (RelatorioIndisponivelException e) {
            return ResponseEntity.status(503).body(e.getMessage());
        }
    }

    private static boolean modoValido(String modo) {
        return "sequencial".equals(modo) || "paralelo".equals(modo);
    }
}
