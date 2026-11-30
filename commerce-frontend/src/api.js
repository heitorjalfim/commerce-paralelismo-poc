export const defaults={mode:'demo',path:'/produtos',update:'PUT'};
export function config(){try{return {...defaults,...JSON.parse(localStorage.getItem('commerce-config')||'{}')}}catch{return {...defaults}}}
export function saveConfig(c){localStorage.setItem('commerce-config',JSON.stringify(c))}
const key='commerce-demo-v1';
function items(){return JSON.parse(localStorage.getItem(key)||'[]')}
function store(data){localStorage.setItem(key,JSON.stringify(data))}
export function validate(p){const nome=String(p.nome||'').trim(), estoque=Number(p.estoque);if(!nome||p.estoque===''||!Number.isSafeInteger(estoque)||estoque<0)throw Error('Informe nome e estoque inteiro não negativo.');return {nome,estoque}}
export async function request(method,path,body,format='json'){const res=await fetch('/backend'+path,{method,headers:body?{'Content-Type':'application/json'}:{},body:body?JSON.stringify(body):undefined});const raw=await res.text();if(!res.ok)throw Error(`HTTP ${res.status}: ${raw.slice(0,300)||res.statusText}`);if(format==='text')return raw;if(!raw)return null;try{return JSON.parse(raw)}catch{throw Error('O backend não retornou JSON válido.')}}
export async function list(){if(config().mode==='demo')return items();const r=await request('GET',config().path);if(Array.isArray(r))return r;if(Array.isArray(r?.content))return r.content;throw Error('Resposta de listagem inesperada. Verifique o contrato da API.')}
export async function get(id){if(config().mode==='demo'){const p=items().find(p=>String(p.id)===String(id));if(!p)throw Error('Produto não encontrado.');return p}return request('GET',config().path+'/'+encodeURIComponent(id))}
export async function create(p){p=validate(p);if(config().mode==='demo'){const data=items();const novo={...p,id:crypto.randomUUID(),version:0};store([...data,novo]);return novo}return request('POST',config().path,p)}
export async function update(id,p,original){p=validate(p);if(config().mode==='demo'){const data=items();const i=data.findIndex(x=>String(x.id)===String(id));if(i<0)throw Error('Produto não encontrado.');data[i]={...data[i],...p,version:data[i].version+1};store(data);return data[i]}return request(config().update,config().path+'/'+encodeURIComponent(id),{...p,...(original?.version!=null?{version:original.version}:{})})}
export async function remove(id){if(config().mode==='demo'){store(items().filter(p=>String(p.id)!==String(id)));return}return request('DELETE',config().path+'/'+encodeURIComponent(id))}

// Os endpoints abaixo sempre consultam o Spring Boot, mesmo com CRUD local.
export async function purchaseProducts(){const rows=await request('GET','/produtos');if(!Array.isArray(rows))throw Error('Resposta inesperada do catálogo.');return rows}
export async function purchase(id){
 if(!/^[1-9][0-9]*$/.test(String(id)))throw Error('Informe um ID numérico positivo.');
 return request('POST','/produtos/'+encodeURIComponent(id)+'/comprar',undefined,'text');
}
export async function report(modo='paralelo'){if(!['sequencial','paralelo'].includes(modo))throw Error('Modo inválido.');return request('GET','/api/relatorios/paralelo?modo='+modo,undefined,'text')}
