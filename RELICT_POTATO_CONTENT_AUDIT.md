# Relict 毒马铃薯功能审计

基线为 Relict 0.4.0。原版证据来自已校验的 `research/historical_assets/24w14potato.jar`，包括语言、方块模型、标签、战利品、配方、群系和特征数据，以及村民交易、削皮器和恶毒马铃薯的客户端字节码。

| 当前注册 ID | 快照对应及用途 | 0.4.0 基线 | 0.4.1 核对项 |
| --- | --- | --- | --- |
| `relict:potone`、`relict:taterstone` | Potone 主地层，锄采获得 Taterstone，精准采集保留 Potone，烧炼可还原 | 已有基础方块和贴图 | 地层、工具、掉落、配方及建筑变体 |
| `relict:terre_de_pomme`、`relict:peelgrass_block`、`relict:corrupted_peelgrass_block` | 马铃薯土与两种表层 | 地表生成，基本掉落 | 检查表层、采集与转化 |
| `relict:gray_potato_peels_block`、`relict:green_potato_peels_block`、`relict:lime_potato_peels_block` | 薯皮物品染色后制成的建材 | 废土地表，仅直接采集 | 薯皮来源、染色、合成 |
| `relict:potato_stem`、`relict:potato_leaves`、`relict:potato_sprouts`、`relict:strong_roots` | 茎干、叶、芽与可攀爬根系 | 树木部分功能，根系可攀爬，芽缺少种树入口 | 木材变体、叶掉落、芽的骨粉生长 |
| `relict:potato_planks`、`relict:potato_stairs` | 原版木质建材及各变体 | 板和楼梯可用 | 木材可燃性及基础变体 |
| `relict:poison_path`、`relict:poison_farmland` | 道路、可耕种农田 | 地面道路、可种旧版马铃薯 | 工具交互、种植、干涸和掉落 |
| `relict:potatoes`、`relict:potato`、`relict:baked_potato` | 作物及食材 | 经由旧世界作物和食物体系 | 保留普通旧世界作物，检查地区收成和烧炼 |
| `relict:baked_potato_bricks`、`relict:charred_baked_potato_bricks` | 装饰建材，有烧炼、切石和变体 | 已有两种基础方块 | 配方、工具、建筑变体 |
| `relict:gravtater`、`relict:vicious_potato` | 荒地材料与可由环境及红石触发的攻击植物 | 荒地生成，植物有随机触发与投射物 | 工具、矿团、触发与冷却 |
| `relict:potato_pedestal` | 通往马铃薯维度的底座 | 废弃传送门处于休眠 | 继续按地区设计保留休眠状态 |
| `relict:potato_eye`、`relict:potato_staff`、`relict:mega_spud_medal` | 之眼定位角斗场，原版大法杖与维度入口交互，纪念章为 Relict 奖励 | 定位、堆肥桶进度、地区缓降和战利品 | 回归既有用途 |
| `relict:batato`、`relict:poisonous_potato_zombie`、`relict:toxifin`、`relict:plaguewhale`、`relict:mega_spud` | 快照的五个独立特殊生物 | 已实现实体、局部生成、状态效果、Boss 十波和五种对应蛋 | 保留注册和主行为，核对召唤、掉落和保存 |
| `relict:potato_villager` 和其刷怪蛋 | 快照使用原版村民实体及换装、特殊货币 | 0.4.0 错误独立注册并沿用普通交易 | 迁移到原版实体和刷怪蛋，独立保存地区外观 |
| `relict:potato/good_plant` | 大法杖对应进度 | 堆肥桶交互颁发 | 保留 ID 和中英翻译 |

四类建筑有独立宝箱数据，沿用 `potato_village`、`potato_mineshaft`、`ruined_portatol` 和 `potato_colosseum`。结构内的定位、奖励及居民生成标记属于工程基础设施。浮岛注册已退役，旧浮岛战利品文件保留为兼容资源。

原版地下证据包括 `ore_taterstone`、`ore_amber`、`ore_gravtater`、`ore_poisonous_potato` 和 `potato_geode`。Potone 矿石只包括铜、铁、金、红石、青金石和钻石。原版晶洞的外层为圆石、中间是花岗岩、内层为马铃薯土并夹有毒马铃薯块。

## 0.4.1 功能与生存获取

| 材料或对象 | 获取和用途 | 完整程度及验证范围 |
| --- | --- | --- |
| Potone、Taterstone | 地下开采。锄用作正确工具，普通开采给 Taterstone，精准采集给 Potone。烧炼 Taterstone 得 Potone。两种材料都有台阶、楼梯、墙和切石配方 | 已实现。回归实际生成区块和 Potone 战利品 |
| 六种 `potone_*_ore` | 地下矿脉。铜、铁、青金石需石锄级别，金、红石、钻石需铁锄级别。矿物使用原有含时运和精准采集的掉落结构，红石保留点亮行为 | 已实现。测试覆盖地层及自然矿脉。逐种用不同附魔反复采集未验证 |
| `resin_ore`、`toxic_resin` | 树脂矿石掉毒树脂，品质按快照中的 a/c/e 权重 4/3/2 保存。精准采集保留矿石，时运影响树脂数量 | 部分。完整杂质系统需原版制箭台流程。自然矿石与战利品表已接入 |
| `amber_gem`、`amber_block` | 在地区内，主手持毒树脂、副手拿羽毛，对制箭台右键，每步提升一级。达到第十级后再提纯得到琥珀，用于交易或九合一压成琥珀块 | 适配。保留等级上升与羽毛催化。每步立即结算，玩家冷却 40 刻。原版的容器、随机规格和杂质未实现 |
| `poisonous_potato_ore`、`poisonous_potato_block` | 矿石掉毒马铃薯，支持时运及精准。九颗合成块，也可从晶洞内层取得。块可拆回九颗或用削皮器获得九颗和一块绿色薯皮 | 已实现基础资源循环。原快照矿石的稀有特殊植株掉落未移植 |
| 马铃薯土、薯皮草、腐化薯皮草、路与农田 | 现有地表或建筑。锄松土、薯皮草及道路形成毒马铃薯农田。干涸和踩踏还原马铃薯土。削皮器从薯皮草取得薯皮并露出马铃薯土 | 已实现基础交互，原快照的草方块全部传播规则未移植 |
| 作物 `relict:potatoes`、食物 `relict:potato`、`relict:baked_potato` | 田野和村庄采收、补种、骨粉催熟、烧炼和烟熏。食物沿用 1.21.1 Potato／Baked Potato 饱食属性 | 保留现有旧作物。未增加快照的 Snektato、切片、油炸食品及炼油链 |
| 薯芽、茎干、树叶、根系 | 薯芽可用骨粉种树，茎干制板。叶片剪切或精准采集，普通破坏概率掉薯芽或木棍。根系可攀爬 | 树木循环已接入。母株和果实吊饰未移植 |
| 16 色常规薯皮、腐化薯皮与薯皮块 | 削皮取得基础和腐化薯皮。任意普通色薯皮可重染，九张压块，削皮器可再拆出九张。原先只有三个地表颜色 | 配方和材料已接入。至少一种削皮行为由测试直调 |
| `relict:potato_peeler` | 剪刀加木棍。238 耐久，可处理薯皮草、腐化薯皮草、薯皮块和毒马铃薯块 | 验证毒马铃薯块转换、产物与数量。历史攻击属性未移植 |
| 马铃薯木板、楼梯、台阶、栅栏 | 茎干制板后用普通工作台做建筑变体，支持原版对应的燃烧与工具机制 | 基础四类已实现。门、按钮、告示牌等额外木制变体仍未实现 |
| 烤马铃薯砖、焦烤马铃薯砖 | 烧马铃薯土得烤砖，再烧取得焦烤砖。两套都有楼梯、台阶、墙、工作台和切石配方 | 基础建材已实现。过期烤砖未移植 |
| Gravtater、Vicious Potato | 荒地表层和矿团提供 Gravtater，可以配合凋灵骷髅头制作危险植物。植物受随机或红石更新触发，对周围目标发射 5 点基础伤害投射物并进入冷却 | 基础功能已实现。快照专属投射物及其所有波形、天气随机性未逐项移植 |
| 马铃薯之眼、休眠基座、大法杖、纪念章 | 毒马铃薯合成眼后定位角斗场，击败薯巨头取得法杖与纪念章。法杖保留地区缓降及堆肥桶进度 | 回归十波和奖励。独立维度和相关传送暂缓 |
| 马铃薯村民 | 原版村民在村庄和地区使用持久化外观。购买付琥珀，出售得毒马铃薯 | 无界面验证成交、补货、重载及普通村民原交易 |

独立实体继续是薯蝠、毒马铃薯僵尸、毒鳍台阶、瘟疫鲸台阶和薯巨头。历史矿井、角斗场等原有标记方块继续负责生成实体。0.4.1 新增的装饰和材料均在上表。 [0.4.1 报告](RELICT_0.4.1_POTATO_FIX_AUDIT.md)
