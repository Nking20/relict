# Relict 后续优化与修复清单

- [x] **原版生物奖杯没有声音（v104 实机反馈，v106 修复）**。奖杯右键现在可按物种播放原版声音，静默或复用其他声音的物种使用对应生物动作音或共享音效。已核对 82 种原版奖杯的声音注册并通过 Java 编译。客户端听感待重启确认。

## 已选定的新增内容，供 Dot 实施

在最新 Relict 工作基准上开发，目标为 Minecraft Java 1.21.1、NeoForge、Java 21。四项都按内置交付设计。玩家安装最终的 Relict 模组即可离线使用，无需额外资源包、教育版或《Minecraft Legends》。Java 1.21.1 已提供的实体与材质直接引用。跨版本资源先核实原文件、游戏版本和可内置分发的条件。交付时列出实际使用的资源及来源。

### 1. 气球

- [ ] 加入 Minecraft 教育版气球，支持原版 16 种染料色。物品栏图标使用教育版原资源。分别核对物品图标与游戏内气球实体的素材和颜色映射。[原版气球图标与玩法](https://zh.minecraft.wiki/w/气球)
- [ ] 玩家可将气球系到围栏或适用的生物上。围栏上作为悬浮装饰，系到生物上能够带动生物升空。箭可射破气球，被释放的生物恢复正常重力。颜色、所系目标和破裂结果在联机中同步。
- [ ] 给出生存获取方式与配方，参考原版的染料、拴绳和气球材料，并结合 Relict 已有材料确定最终配方。按项目已有方式补齐中英文名称与创造栏入口。
- [ ] 验收覆盖 16 色物品栏及放置外观、拴围栏、拴生物、箭射破，以及退出重进后仍正确显示颜色和绑定状态。绑定对象消失或围栏被拆除时，气球应正常解绑或清除。

### 2. 超级肥料

- [ ] 加入教育版超级肥料，使用原版物品贴图。原版物品标识可用 `rapid_fertilizer` 追查。资源确认时记录实际文件名，配方及生存来源可结合 Relict 现有物品设计。[官方化学手册](https://education.minecraft.net/content/dam/education-edition/software-downloads/Chemistry-Lab-Journal.pdf#page=8) · [物品图标与标识](https://zh.minecraft.wiki/w/超级肥料)
- [ ] 对支持的未成熟作物使用一次后，直接达到该作物的成熟状态。优先复用作物现有的状态与交互规则，覆盖小麦、胡萝卜、原版马铃薯及适用的 Relict 作物。对特殊植物先核实是否有可直接到达的成熟状态，避免越过专有生长条件。
- [ ] 验收覆盖至少一种普通作物和一种适用的 Relict 作物。成功时消耗一份并正确更新外观和生长状态。对成熟作物及不适用方块操作时不消耗。补齐中英文名称与创造栏入口。

### 3. 废弃僵尸马马厩

- [ ] 在旧界自然生成 Relict 原创的小型废弃马厩。建筑外观和内部布置由 Dot 设计，能辨认出马栏、储草和出入口即可。接入现有的结构避让和定位机制，保证在新生成的旧界区块中可正常遇到。
- [ ] 每座新生成马厩放置一匹原版 `minecraft:zombie_horse`，直接沿用 Java 1.21.1 自带模型及 `assets/minecraft/textures/entity/horse/horse_zombie.png`。给实体预留足够空间和可出入的通道。按结构持久化方式记录生成，搬走、击杀或反复加载后不能补刷新的马。
- [ ] 沿用现有僵尸马奖杯体系。验收覆盖自然生成、定位指令、首次生成的马匹数量、重载及击杀后不补刷。交付时列出实际结构 ID 和 `/locate structure` 指令。

### 4. 苔藓傀儡

#### 原版来源与当前验证状态

| 项目 | 已查到的证据 |
| --- | --- |
| 实体标识 | 《Minecraft Legends》苔藓傀儡为 `badger:mob_golem_support`。正常游戏中的核心行为是向附近友军喷水治疗。 [实体条目](https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/Legends%3AMossy_Golem) · [Mojang 官方演示（5:10）](https://youtu.be/cxPfsAEfMmA?t=310) |
| 游戏原文件入口 | Steam App `1928870`、Windows depot `1928871` 的公开清单列出了 `data/behavior_packs/badger/entities/mob_golem_support.json`、`mob_golem_support_nis.json` 和 `mob_golem_support_practice_ai.json`。清单可证明行为定义的文件名及位置。 [Steam 安装清单](https://steamdb.info/depot/1928871/) |
| 客户端资源入口 | Mojang 文档确认了 `resource_packs/badger_base`。现有安装目录资料也确认 `data/resource_packs/badger_base/textures/entity/` 下存放游戏实体类贴图。`data/resource_packs/badger/` 可作为本地辅助排查位置。 [Mojang 资源包文档](https://github.com/Mojang/minecraft-legends-docs/blob/main/CustomGameSettings.md) · [安装路径资料](https://www.curseforge.com/minecraft-legends/mods/hero-templates) |
| 贴图参考 | 社区图集汇总了躯体和面部贴图。正式游戏的模型外观及喷水动作以官方演示为参照，图集还列有未用的迫击炮相关素材。 [躯体与面部贴图图集](https://minecraft.wiki/w/Legends:Mossy_Golem#Textures) |
| 待核实 | 本机已检查的 Steam 和 Xbox 常用目录未找到可读的本地安装。模型几何文件、贴图原始文件名、UV 及正式材质绑定尚未从安装包确认，当前也没有可交付的模型文件。 |

#### Dot 素材核实步骤

1. 在可访问的 Windows 游戏安装目录中查找 `data/behavior_packs/badger/entities/mob_golem_support.json`，优先从正常实体入手。Steam 可通过游戏的「浏览本地文件」进入安装目录。Xbox 版安装根目录下通常先进入 `Content`。记下平台和游戏构建版本。
2. 在该安装的 `data/resource_packs/` 下查找客户端文件。搜索 `badger:mob_golem_support`、`mob_golem_support`、`golem_support`、`support_golem`，既查文件名，也查可读配置的内容。依据客户端实体配置沿引用追到实际几何文件、躯体纹理、面部纹理和材质或渲染控制器；需要核对动作时再追动画引用。文件命名和扩展名以实际安装包为准。
3. 记录从实体标识到最终文件的完整引用关系。交付资料注明每个实际命中的相对路径、文件格式、贴图尺寸、躯体和面部对应关系以及可复核的 SHA-256。对照官方演示验证绑定的是正式游玩时出现的版本。
4. 模型或贴图无法从安装包确认时，在交付说明中标出已经查过的位置和仍缺的文件。本项先停在素材调查阶段，等素材来源和内置条件确认后再进入实现。

#### 实施和验收

- [ ] 获得可用于内置的资源后，再规划 Java 版实体渲染。验收时核对躯体、面部、UV、透明部分和游戏中多个方向的显示，检查待机、移动和喷水治疗时渲染正常。
- [ ] 玩法以近距离友方治疗为核心，优先实现可读的喷水或治疗反馈。获取方式、治疗范围、量和冷却留给 Dot 提案，按 Relict 的生存节奏平衡。治疗由服务端结算，敌对生物与满血目标无需获得治疗。出生和重新加载时应保持正常行为。
- [ ] 实施后提供客户端预览、治疗前后的实测结果，以及生存获取方式。进入内置交付的资源应出现在最终模组包内，离线客户端可以正常显示。

## 可选任务：从教育版素材库挑选资源

- 素材库位于 `E:/杰/ModProjects/mc-education-assets`，由本机 Minecraft Education 1.26.34.0 客户端资源整理而成。先用 `index.html` 预览，再从 `catalog.json`、`indexes/item_texture.json` 和 `models/mobs.json` 核对物品图标、实体贴图与模型文件。
- 可考虑交给 Dot 做一小批整合。优先选择能补齐现有内容，或本身能带来明确玩法的素材。先列出每项的来源版本、原始文件路径、Relict 中的用途和预计涉及的资源。气球与超级肥料已有本地接入，可以作为流程参考。
- 确定候选后，只交付使用到的贴图、模型和必要索引。最终交付内置到模组，玩家无需另装教育版或资源包。对外发布前核实对应原资源的分发条件。

## 交付说明

逐项写明实现结果、资源来源、游戏内获取或定位方式、编译结果及实际验证范围。对结构自然生成、跨存档状态及模型外观分别提供对应证据。四项素材和功能可以独立验收，苔藓傀儡的素材调查进度单独标注。
