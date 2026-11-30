# Commerce POC — frontend
Interface independente em HTML, CSS e JavaScript (sem dependências externas). Requer Node.js 18+.

## Executar
Na raiz do repositório Java, extraia a pasta `commerce-frontend` e execute:
```powershell
cd commerce-frontend
npm run dev
```
Abra http://localhost:5173. O modo inicial é demonstração, com armazenamento local no navegador e catálogo inicialmente vazio.

## Integração
Inicie o Spring Boot na porta 8080 (`.\mvnw.cmd spring-boot:run` na raiz Java). No frontend, abra Configuração e selecione API Spring Boot. Se a porta for diferente, antes de iniciar o frontend use `$env:BACKEND_URL='http://localhost:8081'`.
O servidor local faz proxy HTTP para evitar CORS em desenvolvimento. Não é um servidor de produção.

Contrato PROPOSTO, ainda não confirmado no código Java:
- GET /produtos — array de produtos (também aceita resposta paginada com `content`, primeira página apenas)
- GET /produtos/{id} — produto
- POST /produtos — `{ "nome": "Produto", "estoque": 10 }`
- PUT /produtos/{id} — `{ "nome": "Produto", "estoque": 12, "version": 0 }` (version enviada se presente na consulta; PATCH configurável)
- DELETE /produtos/{id} — exclusão

Campos considerados: id, nome, estoque, version. O backend é responsável pela validação, concorrência otimista e integridade. O modo demo não representa concorrência real. A rota base e o método de atualização são configuráveis. Se os DTOs ou rotas diferirem, adapte `src/api.js`. A página de relatórios consome o backend real (veja "Compras e relatórios integrados" abaixo).

## Teste
`npm test` verifica validação e CRUD local. O contrato real precisa ser confirmado e testado com o Spring Boot. Não foi feita alteração no backend.

## Compras e relatórios integrados

As páginas Compras e Relatórios usam o Spring Boot mesmo quando o CRUD está em modo demonstração. Os produtos locais não são enviados ao backend.

Na raiz do projeto, execute `./mvnw spring-boot:run -Dspring-boot.run.profiles=demo` (Linux/macOS) ou ` .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"` (PowerShell). O perfil demo insere três produtos apenas se o banco estiver vazio. Sem esse perfil, nenhum produto é criado automaticamente.

Em outro terminal, execute `cd commerce-frontend` e `npm run dev`. Abra http://localhost:5173. A página Compras consulta `GET /produtos`, envia `POST /produtos/{id}/comprar` e recarrega o estoque após a tentativa. A página Relatórios consulta `GET /api/relatorios/paralelo?modo=sequencial|paralelo` (há um seletor de modo) e apresenta o texto retornado e a duração HTTP total, não um benchmark de CPU. O relatório é real: o backend envia o catálogo ao `relatorio-service` (porta 8081, ver README da raiz), que calcula anúncios duplicados. Esse serviço precisa estar no ar; sem ele a página mostra o erro 503. Para subir tudo de uma vez, use `.\scripts\run-all.ps1` na raiz.

O CRUD de escrita real permanece pendente: POST /produtos, PUT /produtos/{id} e DELETE /produtos/{id} não foram implementados nesta etapa, nem GET /produtos/{id}. Mantenha o CRUD em demonstração até a equipe definir essas rotas.

Teste manual: compre um item com estoque 5 e confirme que passa para 4; repita até zerar; abra Relatórios e gere o relatório. Para testar conflitos simultâneos, utilize o ProductConcurrencyTest do backend. `npm test` verifica o CRUD local e o contrato HTTP com respostas simuladas.
