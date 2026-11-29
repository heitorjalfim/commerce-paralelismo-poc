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

Campos considerados: id, nome, estoque, version. O backend é responsável pela validação, concorrência otimista e integridade. O modo demo não representa concorrência real. A rota base e o método de atualização são configuráveis. Se os DTOs ou rotas diferirem, adapte `src/api.js`. A página de relatórios é apenas uma reserva de navegação.

## Teste
`npm test` verifica validação e CRUD local. O contrato real precisa ser confirmado e testado com o Spring Boot. Não foi feita alteração no backend.
