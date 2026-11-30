package com.origem.commerce.relatorio.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "relatorios_gerados")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RelatorioHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long totalItensDisponiveis;
    private String resumoMetricas;
    private String textoConsolidado;
    private Instant geradoEm;
}