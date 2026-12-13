# 技术遗物外观来源

遗物中的方块与物品共享 Relict 注册 ID，可以正常放置和回收。旧界旅人从技术遗物池抽取商品。已存档旅人保留原有报价和库存用量，可补充新商品。

| 技术遗物 | 外观实现 | 出处 |
| --- | --- | --- |
| 隐形基岩 | 放置后保留一格碰撞及选取轮廓，物品为现有的灰色草顶立方体 | [Invisible Bedrock](https://minecraft.wiki/w/Invisible_Bedrock) |
| 缺失图块 | 采用项目自绘的紫黑棋盘格，并提供楼梯和台阶 | 用户提供的紫黑图块参考，[Reserved6 版本记录](https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/Reserved6#History) |
| 失效的末地折跃门 | 放置后调用 Java 1.21.1 原版动态折跃门着色器，物品栏使用现有星空帧动画 | [End Gateway](https://minecraft.wiki/w/End_Gateway_%28block%29) |
| 张开的潜影盒 | 引用 Java 1.21.1 的原版紫色潜影盒贴图，保留两段壳体和中间透明区域，盒盖高出方块一格的上沿半格 | [Shulker Box](https://minecraft.wiki/w/Shulker_Box) |
| 倒置的阳光探测器 | 直接引用 Java 原版倒置探测器的蓝色顶面和 6 像素薄板模型 | [Daylight Detector](https://minecraft.wiki/w/Daylight_detector) |
| 半张床 | 采用数字 ID 26 放置后的床脚，使用 Java 1.21.1 红床图集，按方块朝向旋转 | [Bed Block Item](https://mcdf.wiki.gg/wiki/Java_Edition%3ABed_%28Block_Item%29) |

渲染所需像素由 Relict 资源与 Minecraft 1.21.1 客户端提供。潜影盒和红床通过方块图集引用原版的实体纹理。
