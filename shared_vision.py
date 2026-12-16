"""Invoke the shared PeopleOps engine using existing authorized local snapshots."""
import argparse,json,subprocess,sys
from pathlib import Path
from urllib.parse import urlencode
from urllib.request import urlopen

def main():
    p=argparse.ArgumentParser()
    for k in ('peopleops','sam','dino','image','output','country'):
        p.add_argument('--'+k,required=True)
    p.add_argument('--reference',action='append',required=True)
    a=p.parse_args()
    if a.country not in ('SV','PE','DO','PA'): p.error('Unsupported country')
    engine=Path(a.peopleops).resolve(strict=True)/'vision/run.py'
    output=Path(a.output)
    raw=output.with_suffix('.vision.json')
    cmd=[sys.executable,str(engine),'--sam',a.sam,'--dino',a.dino,'--image',a.image,'--prompt','leaf','--output',str(raw)]
    for ref in a.reference: cmd+=['--reference',ref]
    subprocess.run(cmd,check=True)
    result=json.loads(raw.read_text())
    result['country']=a.country
    result['engine']='DeltaX-PeopleOps/vision/run.py'
    for match in result['matches']:
        name=match['label']
        url='https://api.gbif.org/v1/species/match?'+urlencode({'name':name})
        try:
            with urlopen(url,timeout=20) as response: taxon=json.load(response)
            match['gbif']={'query':url,'name':taxon.get('scientificName'),'key':taxon.get('usageKey'),'matchType':taxon.get('matchType'),'rank':taxon.get('rank')}
        except Exception:
            match['gbif']={'query':url,'status':'unavailable'}
    result['interpretation']='Reference similarity and taxonomic candidates, not confirmed species'
    with output.open('x',encoding='utf-8') as f: json.dump(result,f,allow_nan=False)
if __name__=='__main__': main()
