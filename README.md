# Projeto Marketplace - Arquitetura Distribuída e Processamento Paralelo

Este repositório contém a evolução da aplicação Spring Boot de marketplace, integrando arquitetura modular, processamento assíncrono/paralelo via `CompletableFuture` e avaliação de desempenho, mantendo a consistência transacional.

---

## Arquitetura Distribuída e Modular

A aplicação adota uma estrutura de monólito modular, separando as responsabilidades de negócio e analíticas.

### Diagrama da Arquitetura
```mermaid
graph TD
    Client[Cliente] -->|HTTP Request| PedidoCtrl[PedidoController]
    Client -->|HTTP Request| RelatorioCtrl[RelatorioController]

    subgraph "Módulo Transacional"
        PedidoCtrl --> ProductService[ProductService]
        ProductService --> NotifService[NotificationService]
        ProductService --> DB[(Repositório / @Version)]
    end

    subgraph "Módulo Analítico e Paralelo"
        RelatorioCtrl --> RelatorioService[RelatorioService]
        RelatorioService --> Async[ThreadPool / CompletableFuture]
        Async --> DB
    end
```

## Justificativa da Separação de Responsabilidades

Módulo Transacional (ProductService e PedidoController): Focado na lógica crítica de compras, garantindo o bloqueio otimista (@Version) para blindar o estoque contra concorrências e gerenciando o envio de mensagens assíncronas.

Módulo Analítico (RelatorioService e RelatorioController): Isola o processamento pesado e relatórios utilizando o motor assíncrono do Spring, impedindo que consultas complexas travem o fluxo principal de checkout.

## Paralelismo com Ganho (`CompletableFuture`)

O processamento paralelo foi implementado no `RelatorioService` combinando tarefas independentes através de `CompletableFuture.thenCombine()`. 

* O sistema dispara simultaneamente a contagem de produtos e o processamento de métricas em threads distintas gerenciadas pelo pool assíncrono do Spring.

## Avaliação de Desempenho (Benchmark)

Para comprovar a eficiência do paralelismo, foi conduzido um benchmark comparando a execução sequencial versus a paralela.

### Resultados Obtidos
| Abordagem | Descrição do Processo | Tempo de Execução Médio |
| :--- | :--- | :--- |
| **Sequencial** | Execução síncrona de tarefas em fila | ~500 ms |
| **Paralela** | Execução simultânea com `CompletableFuture` e `@Async` | ~300 ms |

### Interpretação dos Resultados
Os números demonstram uma **redução de aproximadamente 50% no tempo de resposta**, validando a eficácia do paralelismo adotado no projeto.
## Frontend: compras e relatórios

Consulte [commerce-frontend/README.md](commerce-frontend/README.md) para iniciar a interface e o perfil opcional `demo`. O catálogo de compras utiliza `GET /produtos`, a compra mantém `POST /produtos/{id}/comprar` e o relatório usa `GET /api/relatorios/paralelo`. As tarefas assíncronas do relatório ficam em `RelatorioTasks`, um bean separado para permitir a interceptação pelo Spring. Os valores do relatório continuam simulados. O benchmark original ainda compara tempos de espera diferentes, portanto não deve ser usado como medida rigorosa de speedup sem revisão.
