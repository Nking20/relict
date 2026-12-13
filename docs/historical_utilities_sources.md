# Relict 历史实用品来源与实现

## 加热块和冰弹

- 机制参考 Minecraft Education 的化学组件。Relict 的加热块处理曼哈顿距离 3 内的普通冰和雪层，检查间隔为 40 游戏刻，每次最多检查 62 个邻近位置。它的光照等级为 0。冰弹以触水或命中位置为中心冻结 3×3×3，共处理水源和流动水两种水方块状态，保留含水方块及容器。Relict 增加了半径 2.5 格、伤害 2 点的霜冻溅射，尊重遮挡和原版防冻规则。
- 贴图来自存档中的教育版加热块纹理和基岩版冰弹物品精灵，保留存档提供的像素并转存 PNG。加热块贴图含五帧，Java 版动画暂按每帧 4 刻播放。尚未从教育版客户端资源包复核原始 PNG 字节或动画间隔。冰弹使用同一精灵渲染投射物，命中粒子与音效为 Java 版适配。
- 参考 [Minecraft Education 化学实验手册](https://education.minecraft.net/ja-jp/trainings/chemistry-lab-journal)、[加热块纹理条目](https://minecraft.wiki/w/File:Heat_Block_(texture)_EE1.png)、[冰弹精灵条目](https://minecraft.wiki/w/File:ItemSprite_ice-bomb.png)、[加热块归档纹理](https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/_assets_/5af80496508534f4cdd561aac15bbc50/Heat_Block_%28texture%29_EE1.png) 和 [冰弹归档精灵](https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/_assets_/5af80496508534f4cdd561aac15bbc50/ItemSprite_ice-bomb.png)。

## 无限书盒

- 取自 20w14infinite 原客户端的四张 `textures/block/book_box_{a,b,c,d}.png`。四组方块模型、物品默认模型和按朝向随机外观的方块状态沿用快照定义，模型路径改为 `relict` 命名空间。
- 复核客户端的书盒字节码。随机数使用区块 X、区块 Z、朝向、列和高度，标题也按这些字段组成。每本 16 页，每页 128 字。原版边列 0 和 15 的书盒为空，Relict 让这两列也按同一规则生成书。书优先进入背包，背包放不下时掉在玩家身边。
- 成书使用 `relict:infinite_book`，沿用 Java 原版成书界面。此物品 ID 与村民需要的原版成书及原版复制配方所接受的成书 ID 不同。配方使用书架、末影珍珠和墨囊。
- 客户端 SHA-1 为 `cc5cb23748614a6396ffb77427b4f11f4b6ae99b`。来源为 [Mojang 快照公告](https://www.minecraft.net/en-us/article/every-update-imaginable-coming-minecraft) 和 [Mojang 客户端 JAR](https://piston-data.mojang.com/v1/objects/cc5cb23748614a6396ffb77427b4f11f4b6ae99b/client.jar)。

## Survival Test 骷髅

- 对照 `c0.25_05_st` 的 `Skeleton`、死亡回调及 `Arrow` 构造、渲染、拾取方法。散射发生在死亡动画末段，箭数为 `floor(4 + 3 × (U1 + U2))`，每个随机数独立且均匀分布于 [0,1)。速度 0.4，水平 360°，向上 0–60°。
- 图集 `item/arrows.png` 的前 10 行是棕色玩家箭，后 10 行是骷髅平射用的紫色箭。死亡回调指定了原版唯一玩家为箭的所有者，所以散射用棕色，落地后可拾取。Relict 多人环境允许任意玩家拾取落地的散射箭，每支仍只可拾取一次。原版箭的两行移入各自的现代渲染 UV 区域。只接入 `relict:old_skeleton`。
- 客户端 SHA-1 为 `349630cb1b895335c38b499f84dc28d9f8a38513`。来源为 [BetaCraft 归档索引](https://files.betacraft.uk/launcher/v2/assets/jsons/c0.25_05_st.json) 和 [Omniarchive 归档 JAR](https://vault.omniarchive.uk/archive/java/client-classic/c0.25_05_st.jar)。

## 搬运手套

- 持有同一手套时复用实体的骑乘同步。右键举起或放下，潜行右键抛出，左键触发鸡的升力、骷髅和流浪者的瞄准射击、女巫的伤害药水。射击和升力有 20 刻冷却。流浪者使用不可回收的缓慢箭，以隔离无限弹药循环。
- 鸡在空中缓降，蜘蛛及洞穴蜘蛛在贴墙时攀升。蜜蜂保留玩家部分垂直动量，举着岩浆怪时玩家免疫火焰伤害，末影人偶尔带着玩家传送。猪在头顶倒置并向近处天花板弹跳，有羊毛的羊被抛出时剪毛。苦力怕可被搬运，快照来源未确认有专属手持能力。
- 手套耐久 192，抛出和每次主动能力消耗 1 点。多数持续能力每累计生效 80 刻消耗 1 点。技能输入、数值和药水选择为 Relict 适配。快照中骷髅可自动射击，女巫会根据目标投掷不同药水。
- 参考 [Mojang 原始快照 JAR](https://piston-data.mojang.com/v1/objects/6548ac25265c2726a2cd24dec3820c07ee2b0b4b/client.jar)、[快照所载的生物行为说明](https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/Java_Edition_22w13oneBlockAtATime)。手套图标为 Relict 原创 16×16 像素图，采用铜护腕和分指轮廓。

历史游戏资产归原作者所有。以上链接仅记录出处。完整资源 JAR 通过项目原有 `exportLocalJar` 任务合入旧的历史资源包，同时包含本轮源码资源。

## 蓄跃靴

- 历史资源包直接收录 `25w14craftmine` 客户端的 `assets/minecraft/textures/item/shazboots.png`，物品使用快照沿用的原版平面模型。原快照的穿戴外观是锁链靴，Relict 现有穿戴模型和贴图是依据原图标配色制作的适配。兼容资源使用 1.21.1 的锁链靴物品图标。见 [Shazboots!](https://minecraft.wiki/w/Shazboots%21)。

## Indev 巨木树林树形参考

- 参考 2010 年 2 月 14 日 Indev Woods 的原版画面，保留密集、彼此相接的橡树冠层。见 [Indev Woods 截图与版本记录](https://minecraft.wiki/w/Java_Edition_Indev_20100214)。
- 古橡树的外伸根、长主干和较高分枝取形于巨杉。大橡树的生成高度参数为 22–31，稀有古橡树为 32–72。既有区块中的树不会重新生成。见 [美国国家公园管理局巨杉资料](https://www.nps.gov/seki/learn/nature/bigtrees.htm) 和 [谢尔曼将军树历史全景照片](https://www.nps.gov/npgallery/AssetDetail/01455fe2-6977-4e00-a729-e98259f10313)。
