"""Validate bilingual Patchouli entries and create the server GameTest registry fixture."""
from collections import Counter
from pathlib import Path
import argparse,json,re,struct

root=Path(__file__).resolve().parents[1]
res=root/'src/main/resources'
assets=res/'assets'
base=assets/'relict/patchouli_books/field_guide'
fixture=root/'tools/gametest/resources/data/relict_field_guide_test/guide_refs.json'
types={"patchouli:text","patchouli:spotlight","patchouli:image","patchouli:entity","patchouli:crafting","patchouli:link","patchouli:multiblock","patchouli:relations"}
rid=re.compile(r"[a-z0-9_.-]+:[a-z0-9/_.-]+$")
tag=re.compile(r"\$\(([^)]*)\)")
def read(p): return json.loads(p.read_text(encoding="utf-8"))
def values(lang, folder): return {f.relative_to(base/lang/folder).as_posix()[:-5]:read(f) for f in sorted((base/lang/folder).rglob("*.json"))}
def asset(ref):
    ns,path=ref.split(":",1)
    return assets/ns/path
def canonical(ref):
    ref=ref.split("[",1)[0].split("{",1)[0].strip()
    return ref if ":" in ref else "relict:"+ref
def signature(page):
    if isinstance(page,str): return {"type":"patchouli:text"}
    return {k:v for k,v in page.items() if k not in {"title","text","name","link_text"}}
def dimensions(p):
    data=p.read_bytes()
    assert data.startswith(b"\x89PNG\r\n\x1a\n"),p
    return struct.unpack(">II",data[16:24])
def item(ref, items):
    if ref.endswith(".png"):
        assert dimensions(asset(ref))[0]==dimensions(asset(ref))[1],ref
        return
    for i in ref.split(","):
        if i.startswith(("tag:","#")): continue
        k=canonical(i)
        assert rid.fullmatch(k),ref
        items.add(k)
def compare_links(text, targets, pages):
    for tok in tag.findall(text):
        if not tok.startswith("l:") or tok.startswith(("l:https://","l:http://")): continue
        target,_,anchor=tok[2:].partition("#")
        target=canonical(target)
        assert target in targets,(text,target)
        if anchor: assert any(isinstance(p,dict) and p.get("anchor")==anchor for p in pages.get(target,[])),(target,anchor)
def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--refresh-test-manifest",action="store_true")
    args=parser.parse_args()
    book=read(res/'data/relict/patchouli_books/field_guide/book.json')
    assert book["creative_tab"]=="relict:main" and book["use_resource_pack"]
    model_ns,model_id=book["model"].split(":",1)
    model=read(assets/model_ns/'models/item'/f'{model_id}.json')
    for location in model['textures'].values():
        ns,path=location.split(":",1); assert (assets/ns/"textures"/f"{path}.png").is_file()
    assert dimensions(asset(book["index_icon"]))[0]==dimensions(asset(book["index_icon"]))[1]
    recipe=read(res/'data/relict/recipe/field_guide.json')
    assert any(x.get('modid')=='patchouli' and x.get('type')=='neoforge:mod_loaded' for x in recipe["neoforge:conditions"])
    assert recipe["result"]["id"]=="patchouli:guide_book" and recipe["result"]["components"]["patchouli:book"]=="relict:field_guide"
    catalogs={l:(values(l,"categories"),values(l,"entries")) for l in ("en_us","zh_cn")}
    en= catalogs["en_us"]; zh=catalogs["zh_cn"]
    assert en[0].keys()==zh[0].keys() and en[1].keys()==zh[1].keys()
    assert en[0].keys()=={"entrance","survey","technology","souvenirs","history"}
    assert {x["sortnum"] for x in en[0].values()}==set(range(len(en[0])))
    for k,x in en[0].items():
        assert signature(x).keys()==signature(zh[0][k]).keys()
        assert x["icon"]==zh[0][k]["icon"] and x["sortnum"]==zh[0][k]["sortnum"]
    for k,x in en[1].items():
        y=zh[1][k]; assert x["category"]==y["category"] and x["icon"]==y["icon"] and x.get("sortnum")==y.get("sortnum"),k
        assert [signature(p) for p in x["pages"]]==[signature(p) for p in y["pages"]],k
    refs={k:set() for k in ("items","entities","recipes","block_states","images")}
    counts=Counter()
    warnings=[]
    for lang,(cats,entries) in catalogs.items():
        pages={"relict:"+k:v["pages"] for k,v in entries.items()}
        targets=set(pages)|{"relict:"+k for k in cats}
        for k,category in cats.items():
            assert category["name"] and category["description"]
            item(category["icon"],refs["items"])
        for key,e in entries.items():
            assert e["category"] in {"relict:"+k for k in cats} and e["name"] and e["pages"], (lang,key)
            item(e["icon"],refs["items"])
            for idx,p in enumerate(e["pages"]):
                if isinstance(p,str):p={"type":"patchouli:text","text":p}
                ptype=p["type"]
                assert ptype in types,(key,ptype)
                if lang=="en_us":counts[ptype]+=1
                text=p.get("text","")
                compare_links(text,targets,pages)
                plain=tag.sub(" ",text)
                glyphs=len(re.sub(r"\s","",plain))
                # Conservative warning, not a claim about the client font's actual pagination.
                maxchars=170 if lang=="zh_cn" else 525
                if ptype in {"patchouli:image","patchouli:entity","patchouli:multiblock"}:
                    maxchars=72 if lang=="zh_cn" else 200
                if glyphs>maxchars:warnings.append((lang,key,idx+1,ptype,glyphs))
                if ptype=="patchouli:spotlight":
                    what=p["item"]
                    if isinstance(what,dict) and "item" in what: item(what["item"],refs["items"])
                    elif isinstance(what,str): item(what,refs["items"])
                if ptype=="patchouli:entity":
                    refs["entities"].add(canonical(p["entity"]))
                if ptype=="patchouli:crafting":
                    for value in (p.get("recipe"),p.get("recipe2")):
                        if value:
                            ns,path=value.split(":",1)
                            if ns=="relict": assert (res/'data'/ns/'recipe'/f'{path}.json').is_file(),value
                            refs["recipes"].add(value)
                if ptype=="patchouli:multiblock":
                    section=p["multiblock"]; pattern=section["pattern"]; chars="".join("".join(layer) for layer in pattern)
                    assert len(pattern)==4 and chars.count("0")==1 and set(chars)<=set(section["mapping"]),key
                    assert len({len(l) for l in pattern})==1 and len({len(row) for layer in pattern for row in layer})==1
                    refs["block_states"].update(section["mapping"].values())
                if ptype=="patchouli:image":
                    assert p["images"]
                    for image in p["images"]:
                        assert dimensions(asset(image))==(256,256),image
                        refs["images"].add(image)
                if ptype=="patchouli:relations": assert all(canonical(t) in pages for t in p["entries"]),key
                if ptype=="patchouli:link": assert p["url"].startswith("https://") and p["link_text"],key
    manifest={k:sorted(v) for k,v in refs.items()}
    if args.refresh_test_manifest:
        fixture.parent.mkdir(parents=True,exist_ok=True)
        fixture.write_text(json.dumps(manifest,indent=2)+"\n")
    assert read(fixture)==manifest,"Regenerate GameTest manifest (--refresh-test-manifest)."
    for warning in warnings: print("Layout estimate to review:",*warning)
    print(json.dumps({"chapters":len(en[0]),"entries_per_language":len(en[1]),"pages_per_language":sum(counts.values()),"page_types":counts,
         "images":len(refs["images"]),"estimated_layout_warnings":len(warnings),
         "checked_ref_counts":{k:len(v) for k,v in refs.items()}},ensure_ascii=False))
if __name__=="__main__": main()
