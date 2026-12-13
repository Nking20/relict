"""Run the installed offline Texel exporter in this project's own test workspace."""
import importlib.util
import json
from pathlib import Path

tool=Path('C:/Users/潘迈杰/.codex/tools/minecraft-pixel-workbench')
loader=importlib.util.spec_from_file_location('pixel_workbench',tool/'scripts/workbench.py')
module=importlib.util.module_from_spec(loader);loader.loader.exec_module(module)
settings=json.loads((tool/'config.json').read_text(encoding='utf8'))
settings['output_root']=str((Path.cwd()/'art/texture-lab').resolve())
module.settings=lambda:settings
spec=json.loads(Path('art/texture-lab/iceologer.skin.json').read_text(encoding='utf8'))
with module.Texel() as texel:
    result=texel.call('texel_save',{'spec':spec,'path':'iceologer-native','sheet':True})
    if result.get('isError'):raise RuntimeError(str(result))
    print(result.get('structuredContent',result.get('content')))
