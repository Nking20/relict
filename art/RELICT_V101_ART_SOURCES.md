# Relict v101 art sources

The new Moai atlases use shared position-based UVs and four original color ramps derived from Relict's historical potato textures. The pedestal PNG is byte-identical to Mojang's 24w14potato client. Cutout preserves its 148 transparent ornament pixels over an opaque cap; the raised overlay no longer has neighbor-face culling. No model geometry or gameplay was changed.

Glove design references (no pixels copied): [Artifacts author gallery](https://modrinth.com/mod/artifacts/gallery), especially Power Glove and Feral Claws (small silhouettes); [Mowzie’s Mobs Earthrend Gauntlet model](https://github.com/BobMowzie/MowziesMobs-Public/blob/main/src/main/resources/assets/mowziesmobs/models/item/earthrend_gauntlet.json) (separate icon and held view); [Boxing Gloves author gallery](https://www.curseforge.com/minecraft/mc-mods/boxing-gloves/gallery) (readable cuff and thumb). Relict’s brown/green leather work glove uses four finger peaks and an articulated thumb.

Run `python3 tools/generate_v101_relic_skins.py --preview /tmp/skins.png` and `python3 tools/verify_v101_relic_skins.py --snapshot /path/to/24w14potato.jar --pedestal-preview /tmp/pedestal.png`. Images are offline model/alpha proofs, not screenshots.
