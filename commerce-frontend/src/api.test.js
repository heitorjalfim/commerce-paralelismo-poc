import {test} from 'node:test';import assert from 'node:assert/strict';const map=new Map();globalThis.localStorage={getItem:k=>map.get(k)??null,setItem:(k,v)=>map.set(k,String(v))};const api=await import('./api.js');test('CRUD em modo demo',async()=>{assert.deepEqual(await api.list(),[]);const p=await api.create({nome:'Caneca',estoque:'10'});assert.equal((await api.get(p.id)).estoque,10);await api.update(p.id,{nome:'Caneca azul',estoque:3});assert.equal((await api.list())[0].version,1);await api.remove(p.id);assert.deepEqual(await api.list(),[])});test('validação de estoque e nome',()=>{for(const p of [{nome:'',estoque:1},{nome:'a',estoque:-1},{nome:'a',estoque:1.5},{nome:'a',estoque:''}])assert.throws(()=>api.validate(p))});

test('compra e relatório usam rotas reais e aceitam texto simples', async()=>{
 const original=globalThis.fetch; const calls=[];
 globalThis.fetch=async(url,options)=>{calls.push([url,options.method]);return new Response(url.endsWith('/comprar')?'Compra realizada!':'total de itens: 1500 | modo: paralelo (8 threads)')};
 try{assert.equal(await api.purchase('1'),'Compra realizada!');assert.match(await api.report(),/1500/);assert.deepEqual(calls,[['/backend/produtos/1/comprar','POST'],['/backend/api/relatorios/paralelo?modo=paralelo','GET']]);assert.match(await api.report('sequencial'),/1500/);assert.equal(calls[2][0],'/backend/api/relatorios/paralelo?modo=sequencial');await assert.rejects(api.report('xyz'),/Modo/);await assert.rejects(api.purchase('abc'),/ID/)}finally{globalThis.fetch=original}
});
test('compra exibe os erros HTTP sem repetir a operação', async()=>{
 const original=globalThis.fetch;try{for(const status of [400,404,409]){let count=0;globalThis.fetch=async()=>{count++;return new Response(status===409?'Conflito':'',{status})};await assert.rejects(api.purchase('1'),new RegExp('HTTP '+status));assert.equal(count,1)}}finally{globalThis.fetch=original}
});
test('catálogo de compras consulta o backend em modo demo',async()=>{
 const original=globalThis.fetch;try{globalThis.fetch=async(url,options)=>{assert.equal(url,'/backend/produtos');assert.equal(options.method,'GET');return Response.json([{id:1,nome:'Vaso',estoque:5,version:0}])};assert.equal((await api.purchaseProducts())[0].estoque,5)}finally{globalThis.fetch=original}
});
