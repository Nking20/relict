# 冰术士、旧照片与旧相册传送重做验收报告

日期：2026-11-07  
工程：Relict（`relict`），Minecraft 1.21.1 / NeoForge 21.1.219 / Java 21。

## 1. 实施范围与兼容边界

本轮实际修改了冰术士模型/纹理/声音、照片与相册视觉，以及相册传送安全与反馈。没有改旧世界生成算法、群系、其他实体、下界反应核或照片获取机制，没有复制第三方模组资源。

原 ID `relict:iceologer`、`relict:old_album`、`relict:old_photograph`、`relict:photograph_fragment` 及其既有物品注册保留。新增的仅是六个独立声音事件和客户端模型层，不是重复实体、照片或相框。

当前工程没有可用 Git 工作树，不能提供真实 git diff。修改前的 15 个直接相关源文件/资源已保存在：
`build/tmp/ice-photo-before/`。没有覆盖上一轮生态与转换实现。

## A. 冰术士

### A1. 模型结构前后

修改前：直接使用原版 ILLUSIONER 模型层，加一张蓝色皮肤，兜帽沿用幻术师 hat；没有独立的冰术士骨架资源层，施法没有客户端同步的抬手状态。

修改后：独立 `relict:iceologer/main` 模型层，在本工程创建标准灾厄村民比例的头、长鼻、躯干、双腿、折叠手臂及左右独立施法手臂；增加与头部一起转动的开脸兜帽、18 像素长的轻外扩长袍和一处简洁衣领。不增加浮空冰晶、复杂装饰或发光眼睛。仍用原版 IllagerModel 的行走、看向、交叉手臂、施法、庆祝及原生受伤/死亡渲染流程，不修改原版模型层。

头部约 8×10×8 模型单位，腿长 12，与唤魔者比例一致。新图集 128×64 为不同部位留出独立 UV 空间，仍是一个模型单位约一个纹理像素，并非把脸放大为高清材质。兜帽外扩 0.5 单位，前部透明开口露出灰色面部和长鼻。外袍外扩 0.25，未堆叠细小装饰。

修改纹理：`assets/relict/textures/entity/iceologer.png`。深蓝兜帽、灰蓝长袍、冷灰皮肤、少量浅蓝袖口/衣领，由本地脚本原生绘制，不是复制第三方皮肤。没有单独眼睛发光图层。

参考依据：[Minecraft 官方 2020 投票介绍](https://www.minecraft.net/en-us/article/minecraft-live-vote-for-next-mob)、[Minecraft 官方冰术士视频](https://www.youtube.com/watch?v=Puk8EeTl8tc)，以及本机 1.21.1 IllagerModel 的标准骨架与动画接口。前两者用于官方角色辨识度参考，不把当前自制模型声称为官方原始模型。

Blockbench 接口不可用，因此采用 Java 模型层与 UV 文件级流程。方案及原生图集保留在 `art/texture-lab/ice-photo/`；正/侧/背预览是 UV 示意图，不是游戏截图。

### A2. 动画与落冰攻击

新增同步布尔值 CASTING。开始原有 30 tick 蓄力时进入 SPELLCASTING，命中后恢复 CROSSED；庆祝仍对应 CELEBRATING。客户端抬手取同步数据，不读仅服务端存在的 windup 字段。

保留已有战斗设计：

- 初始冷却 60 tick；
- 锁定距离小于 16 格且有视线的玩家当前位置；
- 蓄力 30 tick，继续生成原雪花与下落冰碎粒子；
- 原范围内造成 5 点伤害、缓慢 II 80 tick；
- 命中后 100 tick 冷却；
- 冰碎的玻璃破裂声音保留，施法准备/过程改为独立事件。

没有改攻击目标/躲避 AI、生成条件、生命属性、掉落或刷怪蛋注册。刷怪蛋未手动客户端放置验收，不把“未改注册”写成已目视测试。

### A3. 独立事件与实际原版素材

Java 注册位置：`historical/IceologerSounds.java`，由原 HistoricalContent 注册入口接入。环境、受伤、死亡、庆祝四个方法均在 Iceologer 覆盖，不再继承 Vindicator 的声音返回值。准备事件在蓄力开始播放；施法事件在 windup 为 15 时播放。

本机 1.21.1 资源索引：`C:/Users/潘迈杰/.gradle/caches/neoformruntime/assets/indexes/17.json`。原版 sounds.json 对象 SHA-1：
`09eab141cce7550f9a74c65db0e9abbb342cf50f`。

| 新声音事件 | 对应原版事件 | 实际音频路径（均 minecraft 命名空间） |
| --- | --- | --- |
| `relict:entity.iceologer.ambient` | entity.evoker.ambient | mob/evocation_illager/idle1～idle4 |
| `relict:entity.iceologer.hurt` | entity.evoker.hurt | mob/evocation_illager/hurt1、hurt2 |
| `relict:entity.iceologer.death` | entity.evoker.death | mob/evocation_illager/death1、death2 |
| `relict:entity.iceologer.prepare_attack` | entity.evoker.prepare_attack | mob/evocation_illager/prepare_attack1、prepare_attack2 |
| `relict:entity.iceologer.cast_spell` | entity.evoker.cast_spell | mob/evocation_illager/cast1、cast2 |
| `relict:entity.iceologer.celebrate` | entity.evoker.celebrate | mob/evocation_illager/celebrate、idle1、idle2 |

共保留 15 个声音列表项。实际读取原版定义，只补 minecraft 命名空间并替换 subtitle，逐项校验变体、音量、音高、权重与原定义相同，没有猜文件名。ambient/hurt/death 继续使用原有 .4 的生物音量；施法准备与施法过程音量 .4。不把原版 OGG 加到源资源或 JAR。

字幕键前缀：`subtitles.relict.entity.iceologer.`。

| 后缀 | 中文 | 英文 |
| --- | --- | --- |
| ambient | 冰术士低语 | Iceologer murmurs |
| hurt | 冰术士受伤 | Iceologer hurts |
| death | 冰术士死亡 | Iceologer dies |
| prepare_attack | 冰术士准备施法 | Iceologer prepares a spell |
| cast_spell | 冰术士施法 | Iceologer casts a spell |
| celebrate | 冰术士庆祝 | Iceologer celebrates |

所有定义位于 `assets/relict/sounds.json`；未写入任何原版 sounds.json。原有其他七个模组声音定义与备份逐项一致。真实游戏字幕方向箭头、听感与音量需要客户端确认，未冒充已听过或看过。

## B. 旧照片、旧相册与残片

### B1. 美术与候选

使用本地像素工作台，照片和相册各保留四个结构不同的 16×16 候选；由 Codex 选择候选 1，选择记录没有伪造用户批准。原因：横向风景在物品栏更清楚，简单树木/山影与泛黄纸边辨识度高，和旧木框统一，不含文字、水印或相机 UI。

资源：

- `textures/item/old_photograph.png`：透明背景、泛黄相纸、褪色树木山影，16×16 RGBA。
- `textures/block/old_album.png`：旧木框与同主题纸页，16×16 RGBA。
- `textures/item/photograph_fragment.png`：仅协调配色及画面，原 alpha 轮廓逐字节保持。
- 照片及残片继续使用原来的 generated 物品模型路径，物品 ID 不变，没有改为需要新物品模型系统的格式。

候选、可复现字符像素配方、技术审查和选择记录：
`art/texture-lab/ice-photo/{old_photograph,old_album}/`。
统一预览：`art/texture-lab/ice-photo/photo-family-proposal.png`。

### B2. 相册模型与方向

原相册是 cube_all、无朝向，没有方块实体。本轮没有删方块实体——原本就不存在；也没有另注册功能重复相框。

新相册模型六个元素：厚实木背板、稍内嵌照片面、四条木框边。包围仍为 16×16×16，与原整格碰撞/选取范围一致。照片面深度 0.5 单位属于有功能的凹面，不是无意义碎装饰；模型检查器对此给出的 sub-unit 提示已明确解释。木面 UV 按实际几何长度映射，避免把完整木纹压缩到一条细框上。

新增水平 facing 属性；放置时照片正面朝向放置玩家，支持四向旋转/镜像。已有存档无 facing 的 old_album 方块状态读为默认 north；旧注册 ID 与原物品仍有效。模型文件：

- `assets/relict/models/block/old_album.json`
- `assets/relict/models/item/old_album.json`
- `assets/relict/blockstates/old_album.json`

四个残片合照片、纸/墨囊/末影珍珠合照片，以及相册原配方均未修改。照片获取与其他交互也未改。

## C. 传送安全与反馈

### C1. 修复的确定问题

原代码检查 albumPos 的 X/Z，却实际使用 player X/Z；无安全位置时直接返回首选高度，可能传入方块/空中/流体。这两处已移除。

保留“手持旧照片右键旧相册进入/返回旧世界”，照片不消耗，不收燃料，不加 UI/祭坛，不改维度 ID。

### C2. 落点和等待过程

1. 用玩家当前位置取整后的 X/Z 作为目标中心；搜索与最终落点统一采用候选方块中心 X+.5/Z+.5，Y 用同一已验证脚部高度。
2. 服务端临时区块票据请求目标周围最多 3×3 个 FULL 区块（含一格危险/碰撞检查余量）。通过后续玩家服务端 tick 查询 getChunkNow 等待，不阻塞调用 getChunk，也不把未加载区块当安全落点。
3. 等待上限 100 tick；超时提示“目标区块暂未就绪”，释放所有本次票据。生成本身的正常邻接依赖由原版处理；“最多九个”指显式请求的 FULL 目标区块，不宣称底层没有相邻生成依赖。
4. 在半径 0→8 格逐圈搜索。每列先查首选 Y 上下 32 格，再查实际已加载区块的 MOTION_BLOCKING_NO_LEAVES 表面高度；不无限扩大。
5. 安全点要求：在世界高度和边界内、周围必要区块已加载、脚下为可完整支撑上表面且无流体、站立身体 AABB 无碰撞、身体和邻近位置无危险。
6. 排除岩浆/水等流体、火、仙人掌、岩浆块、营火、细雪、甜浆果丛、凋零玫瑰、滴水石锥及下界/末地传送门。对邻近一格也保守排除，可能拒绝紧靠水边但不会把玩家强塞进去。
7. 传送前立即重验同一个坐标；找不到就提示取消，没有危险 Y 回退，没有铺永久平台、改地形、放空气或强制区块常驻。
8. 等待中离开初始位置八格、来源维度改变、死亡、相册消失或退出时取消/释放。服务端停止清空待处理表；临时票据另有有限寿命兜底。
9. 成功后清掉坠落距离和原运动速度，避免把原来的高速坠落带到落点。

落点使用实际玩家站立尺寸，不是仅检查两个“空气”格。所有判定与传送在服务端执行；没有客户端自行决定坐标的包。

### C3. 冷却与反馈

复用玩家原版物品冷却：照片成功传送后 20 tick，两手与跨维度共享；等待中用轻量 UUID 待处理表禁止重复排队。失败不加成功冷却、不消耗照片。没有新建复杂存档数据系统。

成功时来源和目标位置各播放低音量翻页声 `minecraft:item.book.page_turn`，音量 .35、音高 .85；各十个小型淡米黄色尘粒，无大量魔法效果。不额外打包音频。

本轮采用需求明确允许的“声音+粒子”轻反馈，未新增屏幕泛白覆盖层；避免为可选效果增加网络包和 HUD 渲染系统，也避免强闪。不是把未实现屏幕转场写成已实现。

## D. 验证结果、限制与文件

### D1. 已执行

- `gradlew.bat --offline compileJava --console=plain`：成功。首次重编译有既有 NeoForge API 过时警告，未以其冒充编译错误。
- `gradlew.bat --offline -PprimJungleGameTest runJungleTest --console=plain`：**全部 19 项 required GameTest 通过**，25 秒。`build/tmp/ice-photo-gametest.log`。
- 在上一轮 15 项基础上新增四项：
  - 冰术士独立环境/受伤/死亡/庆祝返回值、真实准备/施法声音播放、无卫道士事件、30 tick 落冰伤害与缓慢、施法姿态进入/复位；原版唤魔者/卫道士环境事件仍原样。
  - 安全落点、头部碰撞、流体、无支撑、邻近多种危险；相册四向放置/旋转、原整格碰撞、旧无 facing 的 NBT 状态兼容，原配方仍存在。
  - **真实服务端跨维度进入与返回**、实际坐标与检查坐标一致、照片不消耗、重复触发被挡、无合法边界落点失败且不加冷却。
  - 未加载目标先排队、不阻塞；玩家离开后清理待传送，不误传、不加冷却。
- 测试服默认只烘焙原版 flat 世界维度。为验证真实旧世界，测试专用 flat preset 加入本工程**现有**旧世界配置，仅 `-PprimJungleGameTest` 启用，正常构建不包含它。未为测试修改生产维度。
- 嵌入式测试连接没有真实客户端跨维度 ACK/网络玩家循环，所以冷却到期断言显式推进二十次原版 ItemCooldowns 时钟；未声称这等同于真实客户端网络流程的自然到期测试。
- 客户端模型 CPU 烘焙：12 部件、312 个 UV 顶点都在图集内；极端施法姿态矩阵为有限值。`build/tmp/ice-photo-model-check.log`。这不是 GPU 渲染或穿模目视测试。
- 模型检查器：相册六元素、包围 16³、越界 0；照片凹面 0.5 单位属有意设计。模型继承的物品形式不伪报独立元素包围。
- 全部生产资源 JSON 解析：**968 文件通过**。
- 六个声音事件/15 变体与本机原版定义一致；中英字幕齐全；底层 OGG 从真实资源索引定位并校验缓存 SHA-1。仅复制到 build/tmp 验证目录供严格校验器解析，不进入模组包。
- 资源包严格引用校验：**通过，0 warning**。`build/tmp/ice-photo-resource-validation.log`。
- 残片 alpha 轮廓逐字节一致；三种照片相关贴图 16×16 RGBA/二值透明；冰术士 128×64 图集及全部模型区域 UV 范围通过。
- `gradlew.bat --offline build --console=plain`：**BUILD SUCCESSFUL，3 秒**。`build/tmp/ice-photo-build.log`。
- JAR 检查：生产旧世界维度保留；不含测试 qa 类、测试 flat preset 或原版音频文件。普通 Gradle test 为 NO-SOURCE，不能把 GameTest 写成 JUnit 测试。

### D2. 未进行的实机项目

遵守“不要控我的屏幕”，没有操作客户端字幕菜单、放怪、走动或截图验收。不将以下内容写成通过：

- 真实客户端新皮肤/长袍动态观感、极端动画穿插、四向实际光照和手持/掉落观感；
- 音效实际听感、字幕方向箭头、原版与本模组声音同场对比；
- 自然异步生成目标后完成传送、真实网络加载与冷却自然流逝、超时/掉线的客户端表现；
- 多客户端同时触发相册。

其中等待中取消、已加载目标的真实双向传送已自动测过；超时/掉线清理与临时票据上限经过代码检查，但没有伪称都做过真人网络测试。极端慢机器生成超过 100 tick 会安全取消，允许稍后重试，不会强制危险落点。

用户此前要求每次修改后重启。收尾会正常关闭本工程旧开发客户端并发出启动命令；不强制杀进程、不加载或改写用户存档。启动进程不等于上述实机项目已经验收。

### D3. 实际文件清单

Java：

- `src/main/java/com/foam/relict/historical/Iceologer.java`
- `src/main/java/com/foam/relict/historical/IceologerSounds.java`（新增）
- `src/main/java/com/foam/relict/historical/HistoricalContent.java`
- `src/main/java/com/foam/relict/client/IceologerRenderer.java`
- `src/main/java/com/foam/relict/block/OldAlbumBlock.java`
- `src/main/java/com/foam/relict/world/OldWorldTeleporter.java`

资源：

- `src/main/resources/assets/relict/sounds.json`
- `src/main/resources/assets/relict/lang/zh_cn.json`
- `src/main/resources/assets/relict/lang/en_us.json`
- `src/main/resources/assets/relict/models/block/old_album.json`
- `src/main/resources/assets/relict/models/item/old_album.json`
- `src/main/resources/assets/relict/blockstates/old_album.json`
- `src/main/resources/assets/relict/textures/entity/iceologer.png`
- `src/main/resources/assets/relict/textures/item/old_photograph.png`
- `src/main/resources/assets/relict/textures/item/photograph_fragment.png`
- `src/main/resources/assets/relict/textures/block/old_album.png`

制作/验证与测试：

- `tools/prepare_ice_photo_rework.py`
- `tools/validate_ice_photo_rework.py`
- `tools/tests/IcePhotoModelProbe.java`
- `tools/gametest/java/com/foam/relict/qa/IcePhotoGameTest.java`
- `tools/gametest/resources/data/minecraft/worldgen/world_preset/flat.json`（仅测试）
- `build.gradle`（测试参数下才增加上述测试资源目录）
- `PRIM_ICEOLOGER_PHOTO_REWORK_AUDIT.md`

美术候选和来源配方在 art/texture-lab/ice-photo，备份与验证日志在 build/tmp；未改全局像素工具配置。没有本轮外部导出操作。

