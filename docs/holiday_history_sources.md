# 圣诞礼物箱与历史物品来源

| 内容 | 来源与用法 |
| --- | --- |
| 圣诞礼物箱 | Java 1.21.1 的 `textures/entity/chest/christmas.png` 对应红色单箱，`christmas_left.png` 与 `christmas_right.png` 对应绿色双箱。同一种箱子用原版合并状态切换材质，全年有效。 |
| 旧版罂粟 | Mojang Java 1.7.10 客户端中的 `assets/minecraft/textures/blocks/flower_rose.png`。该版本的英文语言文件称这株花为 Poppy。 |
| 草方块台阶 | 复用 Relict 草方块的顶部、侧面草皮叠层和泥土底面。合并后直接使用同一草方块模型。 |
| 蜡块与结晶蜂蜜 | Mojang Java 19w34a 客户端中的 `assets/minecraft/textures/block/wax_block.png` 和 `assets/minecraft/textures/item/crystallized_honey.png`。原快照留下了贴图，Relict 的配方和食物数值为本项目设计。 [19w34a 版本记录](https://minecraft.wiki/w/Java_Edition_19w34a) |
| 旧版僵尸羽毛 | Beta 1.8 前的 0～2 根羽毛掉落，作为 Relict 旧僵尸已有掉落池的补充。 [僵尸版本史](https://minecraft.wiki/w/Zombie#History) |

圣诞礼物箱在运行时引用原版材质。旧版罂粟和两张 19w34a 贴图逐字节进入本地历史资源包和全资源 JAR。普通构建引用 1.21.1 客户端已有的兼容材质。历史贴图仍按项目的本地历史资源规则处理。
