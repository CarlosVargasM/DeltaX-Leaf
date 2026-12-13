import test from 'node:test';
import assert from 'node:assert/strict';
import {queryUrl,fetchOccurrences} from '../gbif.mjs';
const options={country:'Perú',start:2020,end:2024};
test('national occurrence count and absent data',async()=>{
 const u=new URL(queryUrl(options));assert.equal(u.searchParams.get('country'),'PE');assert.equal(u.searchParams.get('limit'),'0');
 const r=await fetchOccurrences(options,async()=>({ok:true,json:async()=>({count:0})}));assert.equal(r.count,0);
 await assert.rejects(()=>fetchOccurrences(options,async()=>({ok:true,json:async()=>({})})),/inválida/);
 assert.throws(()=>queryUrl({...options,start:2025,end:2020}),/inválido/);
});
