# PRIM 历史内容实现审计

版本为 Relict 0.2.0，Minecraft Java 1.21.1，NeoForge 21.1.219，Java 21。工程使用 `relict` 命名空间。当前目录缺少可用的 Git 元数据，本报告按实际改动文件记录。

## 旧版虚空迷雾

旧世界当前建造范围为 Y=0～127。每帧取相机位置减去当前维度的最低建造高度，并将设置的起始距离限制在维度实际高度内。曲线采用连续的 smoothstep 插值。

| 相机距世界底部 | 默认附加强度 |
| --- | ---: |
| 32 格及以上 | 0% |
| 24 格 | 约 16% |
| 16 格 | 50% |
| 8 格 | 约 84% |
| 0 格及以下 | 100% |

在现有旧界空气雾的基础上，随深度缩短可见距离并混入来自当前雾色亮度的深灰色。最深处的远端平面最多 22 格，原始范围已更短时维持更短范围。NeoForge 的渲染雾和计算雾色事件负责表现。距离事件让出已被其他监听器接管的雾，颜色以事件传入的 RGB 为基底。水、岩浆、细雪、失明和黑暗走各自的雾流程。作用域限定为 `relict:old_world` 的客户端渲染。[NeoForge 1.21.1 ViewportEvent](https://github.com/neoforged/NeoForge/blob/1.21.1/src/main/java/net/neoforged/neoforge/client/event/ViewportEvent.java)

深层空气中使用原版灰烬粒子。每 12 游戏刻最多尝试生成一粒，减少粒子时每 24 刻，最少粒子设置下关闭。最多追踪六粒，候选点只检查当前客户端已加载的空气。退出适用环境或关闭设置时清除本效果生成的粒子。

| 客户端 `config/relict-client.toml` | 默认 | 范围 |
| --- | --- | --- |
| `enableVoidFog` | `true` | 开关 |
| `voidFogStartDistance` | `32` | 1～256 格，生效范围受维度高度限制 |
| `voidFogIntensity` | `1.0` | 0～1 |
| `enableVoidFogParticles` | `true` | 开关 |

## Indev 齿轮

历史参考是 Indev 的贴墙齿轮。复刻采用原创的 16×16 灰色金属像素贴图、八个齿和凸起轮毂。当前版本选择静态模型。墙面外观借鉴历史原型，地面放置是本项目的扩展。[Indev 齿轮历史参考](https://minecraft.wiki/w/Gear)

单个 `facing` 属性表示地面与四面墙。齿轮模型与选择及碰撞包围盒最外尺寸均为 12×3×12 模型单位，沿附着方向旋转。支撑必须有完整的附着面，支撑消失后齿轮掉落。用镐可采集。没有方块实体或轮询逻辑。

生存配方把四个原版或旧铁锭放在工作台的上、下、左、右四格，中心留空，一次产出两个齿轮。旧矿井补给矿车每箱另有 12% 概率出现一个齿轮。

## 历史箭袋

原创 16×16 像素图使用 Indev 箭袋的皮筒与露出箭尾的轮廓。工作台使用四块皮革和一根线合成。手持右键打开单槽菜单，显示箭数与容量，也可从背包 Shift 点击存取。一叠空箭袋右键时会在有空格的情况下自动分出一只，背包满时可手动分出一只后使用。[Indev 箭袋历史参考](https://minecraft.wiki/w/Quiver)

- 只接受无额外组件的原版普通箭，容量 64 支。空包沿用默认物品堆叠上限，装箭后上限为 1，取空后恢复默认组件。
- `relict:quiver_arrows` 以 1～64 的整数持久化，空包移除该组件。物品悬浮提示显示「箭矢：数量 / 64」。
- 服务端菜单绑定原持有槽与实际物品栈。每次存取立即提交给该物品栈。菜单内禁止移动绑定箭袋，若箭袋被外部操作移走、丢弃或玩家死亡，旧菜单失效。原版容器同步负责箭槽和锁定槽编号。

组件的磁盘与网络编解码使用 NeoForge 1.21.1 的数据组件机制。[NeoForge 数据组件](https://docs.neoforged.net/docs/1.21.1/items/datacomponents/)

### 弓弩

原版先查找可用弹药。有效的副手弹药以及药箭、光灵箭、烟花和其他已选的特殊弹药保持优先。原版选中背包中的普通箭或没有弹药时，改选装有普通箭的副手箭袋，随后按主背包槽顺序查找。空箭袋或没带箭袋时沿用原版结果。创造模式沿用原版流程。

NeoForge 的 `LivingGetProjectileEvent` 返回临时请求。Mixin 只在原版的 `ProjectileWeaponItem.draw` 消耗阶段处理该请求，重新验证有箭的实际箭袋，把普通箭送入原版 `draw/useAmmo`，再按原版实际扣减量更新服务端箭袋。标记不会进入射出的箭或弩的已装填弹药。弓在实际射击时扣箭，弩完成装填时扣箭。无限、取消松弦、中断装填、多重射击额外弹丸与已装填弩沿用原版判断。已打开的箭袋暂时不参与取箭，避免两个入口同时改写数量。

## 新增注册 ID

| 注册表 | ID |
| --- | --- |
| 方块 | `relict:classic_gear` |
| 物品 | `relict:classic_gear`、`relict:classic_quiver` |
| 容器菜单 | `relict:classic_quiver` |
| 数据组件 | `relict:quiver_arrows` |
| 配方 | `relict:classic_gear`、`relict:classic_quiver` |
| 方块战利品表 | `relict:blocks/classic_gear` |

齿轮与箭袋均加入现有 PRIM 主创造模式栏。

## 验证结果

- `gradlew.bat --offline build --console=plain`，通过，耗时 10 秒。产物为 `build/libs/relict-0.2.0.jar`，已检查新功能类与资源，包内没有测试类。
- `gradlew.bat --offline -PprimJungleGameTest runJungleTest --console=plain`，38 项 required GameTest 全部通过，耗时 32 秒。日志位于 `build/tmp/historical-features-gametest.log`。
- 三组新增 GameTest 覆盖五种齿轮安装朝向、碰撞厚度、方块状态序列化与支撑掉落，以及箭袋实际开包、1／32／64 支、容量上限、拒收非普通箭、Shift 存取、主副手换位与丢弃、死亡掉落、物品序列化。武器测试覆盖取消松弦、蓄力不足、普通弓、无限、原版副手弹药、弩装填中断、多重射击、创造模式及无箭袋回退。现有配方冲突测试同时覆盖两条新增配方。
- 解析了 1023 份主资源 JSON，并检查新增模型与贴图引用、语言键、配方符号、五个朝向和模型边界。齿轮与箭袋分别对比四份本地像素候选，选用了齿轮 1 号和箭袋 2 号。
- 深度曲线按 0.01 格采样验证连续、单调，独立的无头测试确认旧世界的最低高度与高度配置。

## 尚未实机验证

本轮执行的是无头服务端 GameTest。客户端的雾色和帧率、不同液体环境与客户端配置热切换、齿轮模型的实机五向显示、箭袋界面的实际鼠标操作和真实多人连接仍待实机验证。自动测试验证了物品及方块状态的序列化往返。完整关闭再进世界、真实区块卸载再加载属于后续实机检查。

已知兼容边界是雾模组可接管距离渲染，箭袋取箭仅接入原版弓和弩。整合包里的自定义渲染器与自定义远程武器应各自测试。

## 文件清单

| 目录 | 新增或修改的文件 |
| --- | --- |
| `src/main/java/com/foam/relict/` | `RelictMod.java` |
| `src/main/java/com/foam/relict/client/` | `OldWorldFogEvents.java`、`VoidFogConfig.java`、`ClassicQuiverScreen.java` |
| `src/main/java/com/foam/relict/prim/` | `PrimContent.java`、`ClassicGearBlock.java`、`ClassicQuiverItem.java`、`ClassicQuiverMenu.java`、`QuiverAmmo.java` |
| `src/main/java/com/foam/relict/mixin/` | `ProjectileWeaponItemMixin.java` |
| `src/main/resources/` | `relict.additions.mixins.json` |
| `src/main/resources/assets/relict/` | `blockstates/classic_gear.json`、`models/block/classic_gear.json`、`models/item/classic_gear.json`、`models/item/classic_quiver.json`、`textures/block/classic_gear.png`、`textures/item/classic_quiver.png`、`lang/zh_cn.json`、`lang/en_us.json` |
| `src/main/resources/data/relict/` | `recipe/classic_gear.json`、`recipe/classic_quiver.json`、`loot_table/blocks/classic_gear.json`、`loot_table/chests/old_mineshaft.json` |
| `src/main/resources/data/minecraft/` | `tags/block/mineable/pickaxe.json` |
| `tools/gametest/java/com/foam/relict/qa/` | `HistoricalFeaturesGameTest.java` |
| 工程根目录 | `PRIM_HISTORICAL_FEATURES_AUDIT.md` |
