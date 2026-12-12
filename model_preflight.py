"""Inventory and hash local, already authorized model snapshots. No network or inference."""
import argparse
import hashlib
import json
from pathlib import Path

MODELS={"sam3":"facebook/sam3","dinov3-s":"facebook/dinov3-vits16-pretrain-lvd1689m","dinov3-b":"facebook/dinov3-vitb16-pretrain-lvd1689m"}

def sha256(path):
    h=hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda:f.read(1024*1024),b""):
            h.update(chunk)
    return h.hexdigest()

def inventory(key, root):
    if key not in MODELS:
        raise ValueError("Unknown model")
    root=Path(root).resolve(strict=True)
    if not root.is_dir():
        raise ValueError("Model directory required")
    config=root/"config.json"
    if not config.is_file():
        raise ValueError("Missing config.json")
    data=json.loads(config.read_text(encoding="utf-8"))
    weights=sorted(root.glob("*.safetensors"))
    if not weights:
        raise ValueError("No local safetensors found")
    records=[]
    for path in weights:
        size=path.stat().st_size
        if size<1024:
            raise ValueError("Empty or incomplete weight file")
        records.append({"file":path.name,"size_bytes":size,"sha256":sha256(path)})
    index=root/"model.safetensors.index.json"
    if index.is_file():
        expected=set(json.loads(index.read_text(encoding="utf-8"))["weight_map"].values())
        if not expected.issubset({x["file"] for x in records}):
            raise ValueError("Missing weight shards")
    return {"model":MODELS[key],"declared_model_type":data.get("model_type"),"files":records,
            "config_sha256":sha256(config),"status":"local_files_hashed_not_authenticated",
            "inference_verified":False,"official_checksum_verified":False}

if __name__=="__main__":
    p=argparse.ArgumentParser()
    p.add_argument("model",choices=MODELS)
    p.add_argument("directory",type=Path)
    p.add_argument("--output",required=True,type=Path)
    a=p.parse_args()
    with a.output.open("x",encoding="utf-8") as f:
        json.dump(inventory(a.model,a.directory),f,indent=2)
