# Relict 气球：素材与玩法来源

- 玩法依据是 [Minecraft Education 官方《Chemistry Lab Journal》，第 9 页](https://education.minecraft.net/content/dam/education-edition/learning-experiences/chemistry/Chemistry-Lab-Journal.pdf#page=9)。原版结合染料、拴绳、乳胶和氦气，能系围栏、提升生物，并可被箭击破。
- 当前本地构建使用用户从 Minecraft Education 1.26.34.0 提供的化学包资源。物品图标源为 `textures/items/balloon.tga`（16×16），转换 PNG 后按 Relict 染料配色着色，保留原透明通道。实体使用由 `textures/entity/balloon.tga`（22×22）转换的 PNG，模型读取原版 `models/entity/balloon.geo.json`。随模组加载这些资源，无需额外资源包。对外分发前应核实跨版本原图和模型的授权。
- 制作：所需颜色的原版染料、原版拴绳、Relict 毒性树脂，无序合成一个对应气球。可系常规围栏和可升起的陆生生物；玩家、骑乘中或正在载客的生物以及大型、水生、已经无重力或常驻飞行的生物不作为目标。头顶有遮挡或达到建筑高度时不会继续推动。箭能射破气球；潜行右键气球也可释放，不返还物品。
- 气球球体和拴绳使用同一个渲染位置计算。生物气球跟随客户端插值后的生物位置，围栏气球轻微浮动，绳头保持在柱顶。`tools/generate_relict_balloons.py` 生成的是 v105 的旧自绘资源。
