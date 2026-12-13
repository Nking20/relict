# 旧界旅人资源与钩索参考

## 旅人外观

三种外观沿用 Biome Settlers Skin Pack 1 的 Desert Griefer、Desert Hunter、Desert Tamer。来源文件在 `Legacy-Skin-Packs/assets/legacy_skinpacks/skinpacks/biome_settlers_1/`，分别为 `desertgriefer.cpmmodel`、`deserthunter.cpmmodel` 和 `deserttamer.cpmmodel`。逐个提取并校验文件内的 64×64 PNG 字节。Relict 使用宽臂 Steve 模型，未移植 CPM 模型附加部件。[Legacy Skin Packs](https://github.com/Nostalgica-Reverie/Legacy-Skin-Packs)

仓库的许可证将该资源包标为 QLX Studios 的 CC BY-SA 4.0。上游声明未单独证明 Mojang 皮肤可公开分发。三张 PNG 沿用 Relict 的本地历史资源处理方式，普通构建会使用现有人类皮肤作为替代。外观编号保存在实体中。[上游许可证](https://github.com/Nostalgica-Reverie/Legacy-Skin-Packs/blob/main/LICENSE) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)

| PNG | SHA-256 |
| --- | --- |
| desertgriefer.png | `aa4760979af75e1707ac9b82bee9e1d2b17dde1f8eb4c5f8beae2ab5cc59a79c` |
| deserthunter.png | `775e2e1300bb68716d2a3f5d11c17bf1fa1759004450a99a5705fc7b425ebdbc` |
| deserttamer.png | `62def3bcf099183b11f625141798afb8efcad97059d976522bba9b48cd5c2460` |

## 交易音效

人类和旅人共用 Kenney《Interface Sounds》中的 `click_001.ogg`，使用原始 OGG 文件，许可为 CC0 1.0。文件作为短促的成交反馈。[Kenney](https://kenney.nl/assets/interface-sounds) · [作者在 OpenGameArt 的下载页](https://opengameart.org/content/interface-sounds)

## 马铃薯钩索

参考 Hooked 的直线飞行、收回和脱钩跳跃。Relict 钩索通过服务器逐段检测锚点，保留单钩与右键交互。挂住后主动松钩或拉到锚点会保留部分水平动量，并给予短促抬升。射空时钩头沿回程返回玩家。[Hooked 源码](https://github.com/thecodewarrior/Hooked)
