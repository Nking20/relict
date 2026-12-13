"""Stage only this task's resources and their real dependencies for the skill validators.
Also checks all resource JSON syntax, PNG decoding and the byte-exact historical textures.
Does not modify any production resource or save.
"""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import json,shutil
from PIL import Image
from prepare_ecology_resources import ROOT,RES,pairs

STAGE=ROOT/'build/tmp/ecology-validation'
def main():
    manifest=set()
    for file in ['ecology-generated-files.json','recipe-completion-files.json']:
        manifest.update(json.loads((ROOT/'build/tmp'/file).read_text(encoding='utf8')))
    manifest.update(str(p.relative_to(ROOT)) for p in (RES/'data/relict/recipe').glob('vanilla_style_*.json'))
    manifest={p.replace('\\','/') for p in manifest}
    queue=[p.removeprefix('src/main/resources/') for p in manifest if '/assets/' in p or '/worldgen/' in p]
    queue+=['pack.mcmeta']
    for name in ['rascal','human_steve','human_alex']:queue.append(f'assets/relict/textures/entity/{name}.png')
    seen=set()
    with ZipFile(ROOT/'build/moddev/artifacts/neoforge-21.1.219-client-extra-aka-minecraft-resources.jar') as z:
        native=set(z.namelist())
        def ref_asset(kind,ref):
            if not isinstance(ref,str) or ref.startswith(('#','builtin/')):return
            ns,_,path=ref.partition(':')
            if not path:ns,path='relict',ns
            if kind=='models' and ns=='minecraft':return
            queue.append(f'assets/{ns}/{kind}/{path}'+('.png' if kind=='textures' else '.json'))
        def world(kind,ref):
            if not isinstance(ref,str) or ref.startswith('#'):return
            ns,_,path=ref.partition(':')
            if not path:ns,path='relict',ns
            queue.append(f'data/{ns}/worldgen/{kind}/{path}.json')
        while queue:
            name=queue.pop()
            if name in seen:continue
            seen.add(name);source=RES/name;dest=STAGE/name
            assert source.is_file() or name in native,'Missing real dependency: '+name
            blob=source.read_bytes() if source.is_file() else z.read(name)
            dest.parent.mkdir(parents=True,exist_ok=True);dest.write_bytes(blob)
            if name.endswith('.png'):Image.open(BytesIO(blob)).verify()
            if not name.endswith('.json'):continue
            data=json.loads(blob)
            if '/models/' in name:
                for value in data.get('textures',{}).values():ref_asset('textures',value)
                ref_asset('models',data.get('parent'))
                for override in data.get('overrides',[]):ref_asset('models',override.get('model'))
            if '/blockstates/' in name:
                def visit(value):
                    if isinstance(value,dict):
                        if 'model' in value:ref_asset('models',value['model'])
                        for child in value.values():visit(child)
                    elif isinstance(value,list):
                        for child in value:visit(child)
                visit(data)
            if '/worldgen/placed_feature/' in name:world('configured_feature',data.get('feature'))
            if '/worldgen/structure_set/' in name:
                for entry in data['structures']:world('structure',entry['structure'])
            if '/worldgen/biome/' in name:
                for step in data['features']:
                    for feature in step:world('placed_feature',feature)
            if '/worldgen/configured_feature/' in name and data.get('type')=='minecraft:random_selector':
                config=data['config'];world('placed_feature',config['default'])
                for entry in config['features']:world('placed_feature',entry['feature'])
    count=0
    for source in RES.rglob('*.json'):json.loads(source.read_text(encoding='utf-8-sig'));count+=1
    with ZipFile(ROOT/'build/tmp/official_old_textures/minecraft-1.7.2-client.jar') as z:
        for new,old in {'log':'log_jungle','log_top':'log_jungle_top','planks':'planks_jungle','leaves':'leaves_jungle','sapling':'sapling_jungle'}.items():
            assert (RES/f'assets/relict/textures/block/classic_jungle_{new}.png').read_bytes()==z.read(f'assets/minecraft/textures/blocks/{old}.png')
        for material in ['wooden','stone']:
            for part in ['sword','pickaxe','axe','shovel','hoe']:
                assert (RES/f'assets/relict/textures/item/{material}_{part}.png').read_bytes()==z.read(f'assets/minecraft/textures/items/{"wood" if material=="wooden" else material}_{part}.png')
    result={'all_resource_json_parsed':count,'staged_resources_and_dependencies':len(seen),'conversion_pairs':len(pairs()),'historical_png_byte_exact':15}
    (ROOT/'build/tmp/ecology-static-results.json').write_text(json.dumps(result,indent=2),encoding='utf8')
    print(json.dumps(result))
if __name__=='__main__':main()
