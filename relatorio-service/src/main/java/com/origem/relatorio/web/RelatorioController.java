package com.origem.relatorio.web;

import java.util.List;
import java.util.concurrent.ExecutorService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.origem.relatorio.config.PoolConfig.PoolCalculo;
import com.origem.relatorio.calculo.DuplicidadeCalculador;
import com.origem.relatorio.calculo.DuplicidadeCalculador.Item;
import com.origem.relatorio.calculo.DuplicidadeCalculador.Par;
import com.origem.relatorio.calculo.DuplicidadeCalculador.Resultado;

@RestController
@RequestMapping("/relatorios")
public class RelatorioController {

    private static final Logger log = LoggerFactory.getLogger(RelatorioController.class);
    static final int LIMITE_PRODUTOS = 20000;
    static final int TOP = 10;

    private final ExecutorService pool;
    private final int threads;

    public RelatorioController(PoolCalculo poolCalculo) {
        this.pool = poolCalculo.executor();
        this.threads = poolCalculo.threads();
    }

    public record Requisicao(List<Item> produtos, String modo, Double limiar) {
    }

    public record Resposta(String modo, int threads, int totalProdutos, long paresComparados,
                           int paresSimilares, long duracaoMs, List<Par> principais) {
    }

    @GetMapping("/saude")
    public java.util.Map<String, Object> saude() {
        return java.util.Map.of("status", "ok", "threads", threads);
    }

    @PostMapping("/duplicidades")
    public ResponseEntity<?> duplicidades(@RequestBody Requisicao req) {
        if (req == null || req.produtos() == null) {
            return erro(HttpStatus.BAD_REQUEST, "Informe a lista de produtos");
        }
        if (req.produtos().size() > LIMITE_PRODUTOS) {
            return erro(HttpStatus.UNPROCESSABLE_ENTITY, "Catálogo acima do limite de " + LIMITE_PRODUTOS + " produtos");
        }
        String modo = req.modo() == null ? "paralelo" : req.modo();
        if (!modo.equals("sequencial") && !modo.equals("paralelo")) {
            return erro(HttpStatus.BAD_REQUEST, "Modo deve ser 'sequencial' ou 'paralelo'");
        }
        double limiar = req.limiar() == null ? 0.85 : req.limiar();
        if (limiar < 0 || limiar > 1) {
            return erro(HttpStatus.BAD_REQUEST, "Limiar deve estar entre 0 e 1");
        }

        long inicio = System.nanoTime();
        Resultado resultado = modo.equals("paralelo")
                ? DuplicidadeCalculador.paralelo(req.produtos(), limiar, pool)
                : DuplicidadeCalculador.sequencial(req.produtos(), limiar);
        long duracaoMs = (System.nanoTime() - inicio) / 1_000_000;

        int usadas = modo.equals("paralelo") ? threads : 1;
        log.info("[relatorio-service] duplicidades modo={} threads={} produtos={} pares={} similares={} duracaoMs={}",
                modo, usadas, req.produtos().size(), resultado.paresComparados(),
                resultado.paresSimilares().size(), duracaoMs);

        List<Par> principais = resultado.paresSimilares().stream().limit(TOP).toList();
        return ResponseEntity.ok(new Resposta(modo, usadas, req.produtos().size(), resultado.paresComparados(),
                resultado.paresSimilares().size(), duracaoMs, principais));
    }

    private static ResponseEntity<java.util.Map<String, String>> erro(HttpStatus status, String mensagem) {
        return ResponseEntity.status(status).body(java.util.Map.of("erro", mensagem));
    }
}
