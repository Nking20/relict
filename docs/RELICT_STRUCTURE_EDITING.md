# Relict 结构制作与修改

适用于 Minecraft Java 1.21.1 NeoForge。建议用装有 Relict 的创造测试存档搭建和预览，留出一块可以反复覆盖的场地。

## 制作一个结构模板

1. 先搭好结构。把室内必须挖空的房间、入口和通道留成空气。把选框里需要保留原地形的外围空间填成 `minecraft:structure_void`。保存时，模板中的空气会清掉目标位置的方块，结构空位会跳过对应位置。[结构空位](https://minecraft.wiki/w/Structure_Void)
2. 拿结构方块和结构空位。

   ```mcfunction
   /give @s minecraft:structure_block
   /give @s minecraft:structure_void
   ```

3. 把结构方块放在选框外，打开界面切到「保存」。结构名称填写 `diy:foothill_room` 这样的 ID，只使用小写字母、数字和下划线，子目录可用 `/`。
4. 填写「相对位置」和「结构大小」。相对位置等于选框的最小 X、Y、Z 坐标减去结构方块坐标。比如结构方块刚好在选框西边一格，另外两轴对齐，就填 `1 0 0`。长、宽、高分别按 `最大坐标 − 最小坐标 + 1` 计算，按 X、Y、Z 顺序填写。例如 X 宽 9 格、Y 高 6 格、Z 深 11 格，就填 `9 6 11`。Java 1.21.1 的结构方块每轴最多保存 48 格，较大的建筑可以分件保存。[结构方块操作](https://minecraft.wiki/w/Structure_Block)
5. 检查预览框，确认地板、屋顶、门口和机关都在框内。把「包含实体」设为关，然后点击「保存」。刷怪笼、箱子和红石机关是方块及方块实体，照样会保存。Relict 的遗迹生成器会忽略模板里的游离实体。
6. 切到空地，在游戏中试放一次。指令末尾的坐标就是模板原点。[试放指令](https://minecraft.wiki/w/Commands/place)

   ```mcfunction
   /place template diy:foothill_room ~ ~ ~
   ```

7. 取出 `.nbt`。项目自带的默认客户端从 `E:\杰\ModProjects\relict\run\saves` 找存档。如果使用 PCL 或独立启动器，从该实例的游戏目录下找 `saves`。比如 `diy:foothill_room` 保存为：

   ```text
   <存档>/generated/diy/structures/foothill_room.nbt
   ```

## 刷怪笼、箱子和机关

- 刷四肢乱晃史蒂夫时，用 `relict:classic_spawner`，再拿 `relict:human_spawn_egg` 右键它。用 `/data get block <x> <y> <z> SpawnData` 核对实体 ID 为 `relict:human`。保存前让房间有实际生成空间。
- 随机箱使用已有战利品表。把命令里的 `100 64 100` 换成用 F3 瞄准箱子时看到的方块坐标。Relict 项目自带可复用的 `relict:chests/exploration_hillside`。也可新建 `data/relict/loot_table/chests/<名字>.json`，把命令里的 ID 改成 `relict:chests/<名字>`。

  ```mcfunction
  /data remove block 100 64 100 Items
  /data merge block 100 64 100 {LootTable:"relict:chests/exploration_hillside"}
  /data get block 100 64 100 LootTable
  ```

  保存模板时保持箱子未开封。要试掉落就先另放一个模板副本，再开副本里的箱子。固定物品会一起保存为箱子的库存。
- 红石、门、活板门、楼梯和容器的朝向要在试放后检查，最好再试转 90°。水下模板需要检查含水方块、入口和房间是否进水。Relict 的这些小遗迹会随机旋转，山坡遗迹会尝试四个朝向来找入口。

## 修改已经存在的遗迹

### 在游戏里复制一份再改

以「山脚旧哨室」为例，在测试空地放出模板，再改造这份副本。

```mcfunction
/place template relict:exploration/hillside_spawner_room ~ ~ ~
```

用结构方块重新保存为 `diy:hillside_spawner_room_v2`。要沿用原有自然生成条件，最好保留原模板的选框、入口位置和朝向。改了宽度、高度或入口时，也要同步检查结构的生成 JSON。

### 在项目里替换模板

1. 备份旧模板。把新导出的 `.nbt` 复制到 `src/main/resources/data/relict/structure/exploration/hillside_spawner_room.nbt`。数据包里的目录是单数 `structure`，游戏存档导出目录是复数 `structures`。[结构模板位置与格式](https://minecraft.wiki/w/Structure_file)
2. 同一个结构 ID 的生成定义在 `src/main/resources/data/relict/worldgen/structure/hillside_spawner_room.json`。里面的 `template` 引用 `relict:exploration/hillside_spawner_room`。山脚旧哨室的门口局部坐标是 `[4,1,0]`，朝北。`hillside.cover` 是要留在岩土下的检查点。门口、方向或屋顶改动后，按新选框原点更新这些坐标。`hillside.entrance` 用门洞底部第一个空格，也就是进入时玩家双脚所在的格子。
3. 项目测试客户端重启后，用 `/place template` 检查外观，再在旧界适合的地形用 `/place structure` 测试坡度和覆岩条件。用 `/locate structure` 搜索自然生成的位置。

   ```mcfunction
   /place structure relict:hillside_spawner_room ~ ~ ~
   /locate structure relict:hillside_spawner_room
   ```

4. 新模板随以后的区块生成。已经生成的建筑要在存档里手动改造；想把模板强放到旧遗迹上时先备份，并用原结构方块选框对齐坐标和旋转。试放会实际覆盖目标区域。

项目中的 `tools/generate_exploration_ruins.py` 能生成现有原创遗迹模板。它会覆盖脚本所列的 `.nbt`。如果决定用游戏另存的模板作为正式版本，要把这份文件纳入后续维护流程，避免下次生成时被脚本换回去。

### 直接在存档里替换外观

也可以用一个小数据包覆写模板，方便现有 JAR 用户试用。退出测试存档后，按下面的路径放入两个文件。

```text
<存档>/datapacks/relict_structure_edit/
├─ pack.mcmeta
└─ data/relict/structure/exploration/hillside_spawner_room.nbt
```

`pack.mcmeta` 内容适用于 1.21.1 的数据包。

```json
{
  "pack": {
    "pack_format": 48,
    "description": "Relict structure edits"
  }
}
```

进存档后用 `/datapack list enabled` 确认它已启用，再试放同一个模板 ID。当前存档 `generated` 中若也有同名 `relict` 模板，应使用 `diy` 名称保存草稿，避免同名草稿优先于数据包模板。仅替换同名 `.nbt` 会沿用现有结构 ID、群系限制和共享生成池。

## 新增一种会自然生成的遗迹

1. 把原创 `foothill_room.nbt` 放到 `src/main/resources/data/relict/structure/exploration/`。
2. 在 `src/main/resources/data/relict/worldgen/structure/foothill_room.json` 新建生成定义。下面是普通林地小遗迹示例。[结构生成定义](https://minecraft.wiki/w/Structure_definition)

   ```json
   {
     "type": "relict:tutorial_ruin",
     "template": "relict:exploration/foothill_room",
     "site": "woods",
     "biomes": ["relict:old_plains", "relict:old_forest"],
     "step": "surface_structures",
     "spawn_overrides": {},
     "foundation_layer": 0
   }
   ```

3. 按地形选择 `site`。`woods` 用于地表林地或草地，`riverbank` 会检查附近水域，`cellar` 适合埋入地下，`seabed` 要求结构整体位于海平面下，`hillside` 要同时填写 `hillside.entrance`、`opens_toward` 和 `cover`。普通选址中 `foundation_layer` 表示模板里与地面顶层对齐的局部 Y 层。比如让上层入口与地面齐平，地下室向下延伸时，要按模板实际层高设置这个值。
4. 挑对应的共享池，在其 `structures` 列表追加一个成员。例如，在 `src/main/resources/data/relict/worldgen/structure_set/tutorial_surface_ruins.json` 中加入：

   ```json
   { "structure": "relict:foothill_room", "weight": 10 }
   ```

   地下用 `tutorial_buried_ruins.json`，水域用 `tutorial_water_ruins.json`。`weight` 是同池成员争夺候选点时的相对权重。`spacing`、`separation`、`frequency` 控制整个池的候选位置和频率，`spacing` 与 `separation` 的单位是区块。能否落地还取决于地形。
5. 重开测试世界。从模板试放到结构试放，再用 `/locate structure relict:foothill_room` 搜索自然生成的新位置。需要把新结构或模板分享给使用完整 JAR 的人时，在项目中用 `exportLocalJar` 重新导出。

## 制作雪地路标、断墙这一类小地标

这类地表摆件走 `old_small_landmarks` Feature。也可以先在游戏中做一个约 3×3 到 7×7 格的原型，用同样的结构方块步骤保存成 `.nbt`，作为形状参考。记下接触地面的那一层、允许出现的群系、允许旋转的方向、需要避让的树或积雪。

目前的小地标布局写在 `src/main/java/com/foam/relict/world/LegacyRiverAndForestFeatures.java` 的 `SmallLandmarks` 中。`SNOW_MARKER`、`BROKEN_ARCH` 等布局由方块列组成，位置针对实际地表高度计算。候选频率由 `data/relict/worldgen/placed_feature/old_small_landmarks.json` 管理，群系清单在 `data/relict/neoforge/biome_modifier/old_small_landmarks.json`。把 `.nbt` 转为现有布局或实现模板读取后，地标才会加入这个 Feature 的自然生成。

在干净且满足选址的旧界地表可以试放 Feature。

```mcfunction
/place feature relict:old_small_landmarks ~ ~ ~
```

要改已有地标，调整相应的布局和方块选择。要改已有模板遗迹，按上一节换 `.nbt` 和生成定义。巨石柱等由生成代码造出形状的内容，要改生成器中的规则和参数。

## 交付模板时附带的信息

- `.nbt` 和一张入口或正面的截图。
- 模板尺寸，入口的局部 X/Y/Z 和朝向，以及需要贴地的那一层。
- 适用群系和环境，例如雪原坡脚、沙漠地表、河岸、水下或洞穴。
- 箱子希望出什么类型的战利品，刷怪笼刷什么生物，以及哪些机关需要保留。
