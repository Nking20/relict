# Relict historical landmarks / 旧界历史奇观

These are original, scaled interpretations with Relict stone and sandstone materials. 方块布局和微缩模型均为原创建模，使用 Relict 旧界石材和砂岩。

| ID | Template size X×Y×Z | Old World biomes | Placement spacing / separation (chunks) | Form reference |
| --- | --- | --- | --- | --- |
| `gobekli_tepe` | 25×7×25 | Plains, Mountains | 23 / 10 | [UNESCO](https://whc.unesco.org/en/list/1572/) and [excavation Building B](https://whc.unesco.org/document/160483#page=33): two linked recessed enclosures, T-posts and paired center pillars |
| `tiwanaku_sun_gate` | 15×8×13 | Mountains, Plains | 21 / 9 | [Tiwanaku site authority](https://tiwanaku.gob.bo/sitio-arqueologico/): monumental gate with a geometric frieze and low plaza, never a portal |
| `stonehenge` | 31×8×31 | Plains | 26 / 11 | [English Heritage](https://www.english-heritage.org.uk/visit/places/stonehenge/history-and-stories/history/description/): outer sarsens with remaining lintels, inner horseshoe, fallen stones |
| `obelisk` | 9×12×9 | Desert | 19 / 8 | [Egyptian Ministry of Tourism and Antiquities](https://egymonuments.gov.eg/monuments/the-unfinished-obelisk): raised plinth, tapered shaft and pyramidion silhouette |

Old World placement uses the same bounded terrain sampler and landmark exclusions as the Sphinx. Each footprint still accepts at most three blocks of sampled relief. The two wonders eligible in Mountains may use plateaus up to 55 blocks above sea level; Stonehenge and the obelisk retain the 45-block cap. Structures can be located with `/locate structure relict:<ID>` and placed manually with `/place template relict:<ID>`. One corresponding collectible is placed at each Stonehenge or obelisk site; it is decorative, not a power item. The model generator requires only Python 3.
