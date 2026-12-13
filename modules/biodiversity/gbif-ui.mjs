import {fetchOccurrences} from './gbif.mjs';
import {encodeCsv} from './csv.mjs';
const $=id=>document.getElementById(id);
let result=null,revision=0;
function reset(){revision++;result=null;$('gbif-status').textContent='';$('gbif-export').disabled=true;}
for(const id of ['country','gbif-start','gbif-end'])$(id).addEventListener('change',reset);
$('gbif-query').addEventListener('click',async()=>{
 reset();const token=revision;$('gbif-query').disabled=true;
 try{const r=await fetchOccurrences({country:$('country').value,start:Number($('gbif-start').value),end:Number($('gbif-end').value)});if(token!==revision)return;result=r;$('gbif-status').textContent=r.count.toLocaleString('es')+' registros GBIF de presencia con coordenadas; no representa individuos, riqueza ni ausencia de especies.';$('gbif-export').disabled=false;}
 catch(e){if(token===revision)$('gbif-status').textContent='Consulta no completada: '+e.message;}
 finally{$('gbif-query').disabled=false;}
});
$('gbif-export').addEventListener('click',()=>{if(!result)return;const keys=Object.keys(result),url=URL.createObjectURL(new Blob([encodeCsv([keys,keys.map(k=>result[k])])],{type:'text/csv;charset=utf-8'}));const a=document.createElement('a');a.href=url;a.download='DeltaX-GBIF-registros.csv';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);});
