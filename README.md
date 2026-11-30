# Projeto Marketplace: arquitetura distribuída e processamento paralelo

Marketplace de artesanato (Spring Boot). Este repositório entrega a **Parte 2 (Unidade 2)**:
arquitetura distribuída, paralelismo com ganho medido e avaliação de desempenho.

Resumo do que existe:

| Item | Onde |
| --- | --- |
| Backend principal (catálogo, compra com bloqueio otimista, notificação assíncrona) | `src/` (porta 8080) |
| **Serviço de relatórios independente** (processo separado, com o trecho paralelo) | `relatorio-service/` (porta 8081) |
| Comunicação entre os dois: HTTP/JSON | `RelatorioService` (cliente) → `RelatorioController` (serviço) |
| Trecho paralelo | `relatorio-service/.../calculo/DuplicidadeCalculador.java`, método `paralelo` |
| Benchmark | `relatorio-service/.../benchmark/BenchmarkCpu.java` e `scripts/benchmark.ps1` |
| Evidências de execução | `docs/evidencias/` |
| Frontend | `commerce-frontend/` (porta 5173) |

---

## 1. Arquitetura distribuída

```mermaid
graph LR
    U[Navegador] -->|HTTP :5173| F[Frontend Node<br/>servidor + proxy]
    F -->|HTTP /backend/* :8080| B[Backend principal<br/>Spring Boot]
    B -->|JPA| DB[(H2)]
    B -->|"HTTP/JSON POST /relatorios/duplicidades :8081<br/>(envia o catálogo, recebe o relatório)"| R[relatorio-service<br/>Spring Boot]
    R --> P[Pool persistente de threads<br/>cálculo paralelo]
    B -.->|"@Async (em memória)"| N[NotificationService]
```

Fluxo do relatório: o frontend chama `GET /api/relatorios/paralelo?modo=sequencial|paralelo` no backend;
o backend lê o catálogo do banco, envia os produtos por HTTP ao `relatorio-service`, que compara todos os
pares de anúncios e devolve quantos são possíveis duplicados; o backend formata a resposta.
Se o serviço de relatórios estiver fora do ar, o backend responde **503** e continua atendendo catálogo e
compras (não há resposta falsa nem "fallback" silencioso).

### Por que cada parte existe separada

| Parte | Responsabilidade | Por que separada |
| --- | --- | --- |
| Frontend (Node) | Telas e proxy para evitar CORS | Cliente independente do backend; só conhece o contrato HTTP. |
| Backend principal | Catálogo, compra transacional (`@Version`), acesso ao banco | É o dono dos dados e da regra crítica de estoque; precisa responder rápido e não pode ser bloqueado por cálculo pesado. |
| **relatorio-service** | Relatório de duplicidades (CPU intensiva, O(N²)) e o pool de threads | Isola a carga pesada num processo próprio: um relatório lento ou com falha não derruba nem atrasa o checkout; o número de threads se ajusta sem mexer no backend; pode ser escalado/implantado à parte. |
| H2 | Persistência | Banco em memória, adequado ao estudo; só o backend o acessa. |

O que **não** foi separado de propósito: compra, catálogo e notificação continuam no backend principal. Não há
necessidade nem tempo para microsserviços por domínio, e a compra depende de transação única com o estoque.

---

## 2. Paralelismo com ganho

**Tarefa real:** detecção de anúncios duplicados. Cada produto é comparado com todos os demais
(N·(N−1)/2 pares) pela distância de Levenshtein sobre o nome normalizado (sem acento, minúsculo). O custo
cresce com o quadrado do catálogo. Não há `sleep` nem trabalho simulado.

**Onde está o trecho paralelo:** `DuplicidadeCalculador.paralelo(...)`. As linhas da matriz de pares são divididas
em blocos de 8 e enviadas a um `ExecutorService` de tamanho fixo (pool persistente criado em `PoolConfig`,
uma thread por processador lógico por padrão). `sequencial(...)` usa **a mesma função de comparação**
(`compararLinha`) e a mesma ordenação final; só muda quem executa. Os testes garantem que os dois modos
produzem exatamente o mesmo resultado.

---

## 3. Avaliação de desempenho

### Metodologia

- **O que foi medido:** tempo de execução (latência de uma geração do relatório), com derivação de vazão
  (throughput, em pares comparados por segundo) e speedup (mediana sequencial ÷ mediana paralela).
- **Como:** `BenchmarkCpu` (Java puro, `System.nanoTime`) executado por `scripts/benchmark.ps1`.
  Aquecimento do JIT (3 rodadas), **5 repetições por tamanho**, ordem sequencial/paralelo alternada a cada repetição,
  mediana reportada (mínimo e máximo no CSV), verificação de igualdade exata entre os dois resultados em cada repetição
  (o benchmark falha se divergirem).
- **Dados:** catálogo sintético determinístico (semente 42) com nomes de artesanato e cerca de 10% de anúncios
  duplicados; tamanhos de 10 a 2000 produtos.
- **Ambiente:** Windows 11 Home, Java 22.0.2, **8 processadores lógicos**, pool de 8 threads, máquina de desenvolvimento
  com outros programas abertos (sem isolamento de CPU). Os números são específicos desta máquina.
- **Ponta a ponta:** `scripts/evidencia.ps1` mede o tempo visto pelo cliente HTTP através do backend, com 1000 produtos no H2.

### Resultados: CPU (sequencial x paralelo)

Execução registrada em `docs/evidencias/benchmark-cpu.txt` e `.csv`:

| Produtos | Pares comparados | Sequencial (ms) | Paralelo (ms) | Speedup | Throughput seq. (pares/s) | Throughput par. (pares/s) |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 10 | 45 | 0,7 | 0,8 | **0,88x** | 61.830 | 54.204 |
| 25 | 300 | 3,1 | 2,6 | 1,23x | 95.323 | 117.005 |
| 50 | 1.225 | 15,7 | 5,9 | 2,68x | 78.030 | 209.373 |
| 250 | 31.125 | 299,8 | 70,3 | 4,26x | 103.811 | 442.506 |
| 1000 | 499.500 | 4.809,3 | 1.003,8 | 4,79x | 103.861 | 497.614 |
| 2000 | 1.999.000 | 19.886,9 | 4.027,7 | 4,94x | 100.518 | 496.314 |

### Resultados: ponta a ponta (backend → HTTP → serviço), 1000 produtos

Duas rodadas de cada modo em `docs/evidencias/execucao-comunicacao.txt`:

| Modo | Tempo no serviço (ms) | Tempo visto pelo cliente (ms) |
| --- | ---: | ---: |
| Sequencial (1 thread) | 5.035 / 4.946 | 5.813 / 5.002 |
| Paralelo (8 threads) | 1.107 / 1.089 | 1.174 / 1.138 |

### Interpretação

- **Onde houve ganho:** com carga suficiente (≥ 250 produtos) o paralelo é ~4,3x a ~4,9x mais rápido, e a vazão sobe de
  ~100 mil para ~500 mil pares/s. Os pares são independentes entre si, então o trabalho se divide bem.
- **Onde não houve ganho:** com 10 produtos (45 pares, menos de 1 ms) o paralelo é **mais lento (0,88x)**: o custo
  fixo de dividir em tarefas, submeter ao pool e juntar os resultados supera o cálculo. Com 25 produtos o ganho é quase
  nulo (1,23x). Por isso o modo sequencial existe e a escolha de modo é explícita.
- **Por que o speedup é ~4,9x e não 8x:** a máquina tem 8 processadores *lógicos* (não necessariamente 8 núcleos físicos
  independentes), e há custo de criação/junção de tarefas, alocação de memória e outros programas rodando. O ganho
  cresce com o tamanho e estabiliza perto de 5x.
- **Relação com a arquitetura:** a separação em um serviço próprio acrescenta uma chamada HTTP e serialização do
  catálogo; no ponto 1000, isso custa cerca de 50–70 ms nas chamadas já aquecidas (tempo do cliente menos tempo no
  serviço); a primeira chamada ao serviço custou ~0,8 s a mais por inicialização do cliente HTTP e do JSON. Ambos são
  pequenos frente aos segundos economizados pelo paralelismo. Para catálogos minúsculos, o custo da rede e do JSON pesa mais que o cálculo e a
  separação não traz vantagem de latência: ela se justifica pelo isolamento da carga pesada, não pela velocidade da
  chamada pequena.
- **Variação entre execuções:** duas execuções do benchmark nesta máquina deram speedup de ~5,3x e ~4,9x nos tamanhos
  grandes; a variação vem de uso de CPU por outros programas e de frequência do processador. O resultado registrado é
  o da última execução.

### Limitações (honestas)

- Medidas em uma única máquina, com serviços no mesmo computador (rede local, sem latência real entre hosts).
- A carga ponta a ponta é uma rodada curta de 2 repetições por modo, não um teste de carga com concorrência de clientes.
- O catálogo é sintético e os nomes são curtos; a qualidade da detecção de duplicados não foi avaliada, apenas o desempenho.
- A "fila" de notificação continua sendo `@Async` em memória (não é uma fila durável).

---

## 4. Evidência de que a comunicação funciona

`docs/evidencias/`:

- `execucao-comunicacao.txt`: execução real dos dois processos. Mostra o serviço no ar, o backend com 1000 produtos,
  chamadas nos dois modos, a resposta JSON e, depois de derrubar o serviço, o **HTTP 503** com o catálogo ainda funcionando.
- `backend.log` e `relatorio-service.log`: logs dos dois processos (linhas `[backend] chamando relatorio-service...`
  e `[relatorio-service] duplicidades modo=... threads=... duracaoMs=...` mostram a mesma chamada nos dois lados).
- `benchmark-cpu.txt` e `benchmark-cpu.csv`: resultados do benchmark.

---

## 5. Como rodar

Pré-requisitos: JDK 17 ou superior e Node.js 18+. No PowerShell, na raiz do repositório:

```powershell
# sobe relatorio-service (8081), backend (8080 ou próxima porta livre, perfil demo com 1000 produtos) e frontend (5173)
.\scripts\run-all.ps1

# somente o benchmark (salva em docs\evidencias\)
.\scripts\benchmark.ps1

# regenera a evidência de comunicação (sobe os dois processos e os derruba ao final)
.\scripts\evidencia.ps1
```

Os scripts ajustam o `JAVA_HOME` apenas para a execução se ele estiver apontando para um JDK inexistente.
Se a porta 8080 estiver ocupada na sua máquina, o backend usa a próxima livre e o frontend é apontado para ela.

Manualmente:

```powershell
.\mvnw.cmd -f relatorio-service\pom.xml spring-boot:run
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--app.demo.quantidade=1000"
cd commerce-frontend; npm run dev
```

Endpoints:

| Serviço | Rota | Descrição |
| --- | --- | --- |
| backend | `GET /produtos` | lista produtos |
| backend | `POST /produtos/{id}/comprar` | compra 1 unidade (409 em conflito de concorrência) |
| backend | `GET /api/relatorios/paralelo?modo=sequencial\|paralelo` | relatório em texto |
| backend | `GET /api/relatorios/duplicidades?modo=...` | relatório em JSON com os pares mais parecidos |
| relatorio-service | `POST /relatorios/duplicidades` | cálculo (recebe `produtos`, `modo`, `limiar`) |
| relatorio-service | `GET /relatorios/saude` | verificação de saúde |

### Testes

```powershell
.\mvnw.cmd test                              # backend: concorrência de estoque + cliente do relatório
.\mvnw.cmd -f relatorio-service\pom.xml test # serviço: cálculo, igualdade sequencial = paralelo, API
cd commerce-frontend; npm test               # frontend
```

---

## 6. Consistência transacional (Parte 1, mantida)

`ProductConcurrencyTest` dispara 15 compras simultâneas para 10 unidades. O campo `@Version` do `Product` faz o
banco recusar escritas concorrentes sobre a mesma versão (resposta 409); o estoque nunca fica negativo e
compras aprovadas + estoque final = estoque inicial. Compras recusadas por conflito não são repetidas
automaticamente.
