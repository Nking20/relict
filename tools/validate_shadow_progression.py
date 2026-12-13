"""Scoped static validation; actual registry/trigger validation lives in ShadowResidentGameTest."""
from pathlib import Path
import json,shutil
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';STAGE=ROOT/'build/tmp/shadow-data-validation'
def main():
    parsed=0
    for p in RES.rglob('*.json'):json.loads(p.read_text(encoding='utf-8-sig'));parsed+=1
    advances={p.stem:json.loads(p.read_text(encoding='utf8')) for p in (RES/'data/relict/advancement/old_world').glob('*.json')}
    assert len(advances)==42
    langs=[json.loads((RES/f'assets/relict/lang/{l}.json').read_text(encoding='utf8')) for l in ['zh_cn','en_us']]
    for name,data in advances.items():
        assert data.get('criteria') and data['display']['hidden'] is False
        assert all(c['trigger']!='minecraft:impossible' for c in data['criteria'].values())
        assert all(ref in data['criteria'] for row in data['requirements'] for ref in row)
        for key in ['title','description']:
            for lang in langs:assert data['display'][key]['translate'] in lang
        seen=set();current=name
        while current!='root':
            assert current not in seen;seen.add(current);parent=advances[current]['parent'];assert parent.startswith('relict:old_world/');current=parent.rsplit('/',1)[1];assert current in advances
    files=json.loads((ROOT/'build/tmp/shadow-progress-files.json').read_text(encoding='utf8'))
    paths=[p.replace('\\','/').removeprefix('src/main/resources/') for p in files if '/data/' in p.replace('\\','/')]
    paths+=['pack.mcmeta','data/relict/worldgen/structure_set/farmsteads.json','data/relict/worldgen/structure/timber_farmhouse.json','data/relict/worldgen/structure/stone_farmhouse.json']
    for path in paths:
        dest=STAGE/path;dest.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(RES/path,dest)
    lodge=json.loads((RES/'data/relict/worldgen/structure/shadow_lodge.json').read_text())
    for biome in lodge['biomes']:assert (RES/f'data/relict/worldgen/biome/{biome.split(":")[1]}.json').is_file()
    assert not (RES/'assets/relict/models/item/faded_spirit_dust.json').exists()
    assert not (RES/'assets/relict/textures/item/faded_spirit_dust.png').exists()
    for lang in langs:assert 'item.relict.faded_spirit_dust' not in lang
    result={'resource_json_parsed':parsed,'visible_advancements':len(advances),'localized_title_description_pairs':len(advances)*2,'advancement_cycles':0,'retired_dust_assets_removed':True}
    (ROOT/'build/tmp/shadow-static-results.json').write_text(json.dumps(result,indent=2),encoding='utf8');print(json.dumps(result))
if __name__=='__main__':main()
