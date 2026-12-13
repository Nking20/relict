"""Native 16x16 redesign candidates. Production textures are read-only references.

Four structural directions: classic flecks; broad tufts / embedded ore; layered
stone / thin seams; weathered patches / chunky cast metal. No image generation
service, extracted vanilla artwork, or high-resolution downsampling is used.
"""
from __future__ import annotations

import importlib.util
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
LAB = ROOT / "art/texture-lab"
TOOL = Path(r"C:\Users\潘迈杰\.codex\tools\minecraft-pixel-workbench")
OUT = LAB / "overhaul-20261027-v2"
ASSETS = ROOT / "src/main/resources/assets/relict/textures"
LABELS = ["经典细粒", "朴素古矿", "冷灰层理", "荒野风化"]

GRASS = {"d": "#456735", "s": "#52763A", "m": "#638B42", "l": "#79A451", "h": "#92B567"}
STONE = {"d": "#59605B", "s": "#696F68", "m": "#7A7F75", "l": "#8D9185", "h": "#9DA090"}
DIRT = {"D": "#544334", "S": "#69503A", "M": "#806244", "L": "#96754F", "H": "#AC8B62"}
STEEL = {"O": "#283D3C", "D": "#384C4A", "S": "#455858", "M": "#6C8583", "L": "#A2B8AF", "H": "#D9E2CD", "w": "#60442B", "v": "#97703F", "u": "#BC9155"}


def blank(fill="."):
    return [[fill] * 16 for _ in range(16)]


def stamp(grid, x, y, rows, wrap=False):
    for dy, row in enumerate(rows):
        for dx, char in enumerate(row):
            if char == ".":
                continue
            px, py = x + dx, y + dy
            if wrap:
                px, py = px % 16, py % 16
            if 0 <= px < 16 and 0 <= py < 16:
                grid[py][px] = char


def polygon(grid, coords, color):
    mask = Image.new("1", (16, 16))
    ImageDraw.Draw(mask).polygon(coords, fill=1)
    for y in range(16):
        for x in range(16):
            if mask.getpixel((x, y)):
                grid[y][x] = color


def grass(style):
    grid = blank("m")
    patterns = [
        [(1, 1), (7, 0), (12, 2), (4, 5), (10, 6), (0, 9), (6, 10), (13, 11), (3, 14), (10, 15)],
        [(1, 1), (10, 0), (5, 6), (13, 8), (0, 12), (8, 13)],
        [(0, 1), (8, 5), (2, 11), (12, 14)],
        [(3, 0), (11, 2), (0, 6), (7, 10), (14, 13)],
    ]
    motifs = [["hl", ".s"], [".ll.", "lhml", ".ms.", "..s."], ["lllll.", ".lmmll", "..ssm.", "...ss."], [".ll.", "lmlm", "msms", ".ss."]]
    for x, y in patterns[style]:
        stamp(grid, x, y, motifs[style], wrap=True)
    return grid


def stone(style):
    # Authored surfaces, not repeated pebble stamps: broad rock planes remain
    # connected across the native grid and the 3x3 preview reveals repetition.
    surfaces = [
        ["mmllmmssmmmllmmm", "mllmmssmmmllmmms", "llmmmsmmllmmssmm", "mmmssmmllmmsdssm",
         "mmssmmmmmmsdssmm", "msdssmllmmssmmll", "mssmmllhlmmmmlll", "mmmmlmmllmmssmll",
         "llmmssmmmsdsmmmm", "lmmssdsmmssmmllm", "mmmsdssmmmmllhlm", "llmmssmmllmmmllm",
         "lmmmmlmllmmssmmm", "mmssmmmllmmsdsmm", "mssdsmmmmmssmmll", "mmsmmllmmmllmmml"],
        ["mllllmmmmmssmmmm", "llhllmmmmssssmmm", "lmmmssmmssddssmm", "mmmsssdssddssmmm",
         "mmssmmmsssssmmll", "ssmmmmmmmssmmlll", "smmlllmmmmmmllhl", "mmllhllmmmmmllll",
         "mllllmmssmmmmmll", "llmmmmmssdssmmmm", "lmmsssmmssddssmm", "mmssddssmmssssmm",
         "mssdddssmmmssmmm", "mmssssmmllllmmmm", "mmmmmmmlhlllmmmm", "mmmllllllmmmmmss"],
        ["mmllllmmmmmmmlll", "lllllmmmmlllllll", "mmmmmmmllllmmmmm", "ssssmmmmmmmmmsss",
         "sdsssssmmsssssss", "sssmmmmmmmmmssss", "mmmmllllllllmmmm", "mllllllhllllllmm",
         "llllmmmmmmmmmmll", "mmmmmsssssmmmmmm", "ssssssdssssmmsss", "sssssmmmmmmmmsss",
         "mmmmmmmmmllllmmm", "mlllllllhllllllm", "lllllmmmmmmmmmll", "mmmssssmmmmmmmmm"],
        ["lllmmmmssmmmllll", "llhllmmssmmllhll", "lmmmmsdssmmllllm", "mmmssddssmmmmmms",
         "mmssddsssmmmmsss", "msssssmmmmllmsss", "ssmmmmllllhllmss", "smmmlllhlllmmmmm",
         "mmmlhllllmmssmmm", "mmllllmmmssdsmmm", "llllmmmmmssddssm", "llmmmmllmmssddss",
         "mmmmmllhllmsssss", "ssmmllhlllmmmmss", "dssmmllllmmmssds", "ssmmmmmmmllmmsds"],
    ]
    return [list(row) for row in surfaces[style]]


def grass_side(style):
    grid = blank("M")
    for x, y in [(1, 4), (8, 6), (13, 4), (4, 10), (12, 12), (0, 14)]:
        stamp(grid, x, y, ["LSM", ".SD"], wrap=True)
    depths = [
        [3, 3, 4, 2, 3, 4, 3, 3, 2, 4, 3, 4, 3, 2, 3, 3],
        [3, 3, 4, 5, 4, 3, 2, 3, 3, 4, 5, 4, 3, 2, 3, 3],
        [3, 3, 3, 4, 4, 3, 3, 3, 2, 2, 3, 3, 4, 4, 3, 3],
        [3, 4, 5, 3, 2, 3, 4, 3, 3, 5, 4, 2, 3, 4, 3, 3],
    ][style]
    for x, depth in enumerate(depths):
        for y in range(depth):
            grid[y][x] = "l" if y == 0 and x % 4 < 2 else "m"
        grid[depth - 1][x] = "s"
    return grid


def ore(style):
    grid = stone(style)
    clusters = [
        [(2, 2, ["LM", "SD"]), (10, 2, ["LM", "SD"]), (6, 7, ["HL", "MS"]), (2, 12, ["LM", "SD"]), (12, 11, ["LM", "SD"])],
        [(2, 3, [".L.", "HLM", ".SD"]), (10, 8, ["HL.", "LMS", ".DD"]), (3, 12, ["LM", "SD"])],
        [(1, 3, ["LM....", ".LM...", "..MS..", "...SD."]), (9, 9, ["HL....", ".LM...", "..MS..", "...DD."])],
        [(3, 2, [".LL.", "HLMS", "MSSD", ".DD."]), (9, 10, ["HLMS", "LMSD", ".DD."])],
    ]
    for x, y, pattern in clusters[style]:
        stamp(grid, x, y, pattern)
    return grid


def ingot(style):
    grid = blank()
    outlines = [
        [(1, 7), (5, 3), (12, 3), (15, 6), (15, 10), (11, 13), (1, 10)],
        [(1, 6), (4, 3), (13, 3), (15, 5), (15, 11), (12, 13), (1, 11)],
        [(1, 9), (10, 2), (14, 3), (15, 7), (6, 14), (1, 13)],
        [(1, 7), (3, 4), (12, 3), (15, 6), (14, 11), (12, 13), (2, 12)],
    ]
    tops = [
        [(2, 7), (6, 4), (12, 4), (14, 6), (10, 9)],
        [(2, 6), (5, 4), (13, 4), (14, 5), (11, 8), (2, 8)],
        [(2, 9), (10, 3), (13, 4), (5, 11)],
        [(2, 7), (4, 5), (12, 4), (14, 6), (11, 9), (3, 9)],
    ]
    polygon(grid, outlines[style], "O")
    fronts = [
        [(2, 8), (10, 10), (10, 12), (2, 10)],
        [(2, 9), (11, 9), (11, 12), (2, 10)],
        [(2, 10), (5, 12), (5, 13), (2, 12)],
        [(3, 10), (11, 10), (11, 12), (3, 11)],
    ]
    sides = [
        [(11, 10), (14, 7), (14, 10), (11, 12)],
        [(12, 8), (14, 6), (14, 11), (12, 12)],
        [(6, 12), (14, 5), (14, 7), (6, 13)],
        [(12, 9), (14, 7), (13, 11), (12, 12)],
    ]
    polygon(grid, fronts[style], "M")
    polygon(grid, sides[style], "S")
    polygon(grid, tops[style], "L")
    if style == 1:
        stamp(grid, 4, 4, ["HHHHHH"])
        stamp(grid, 3, 9, ["SSSSSSS"])
    elif style == 2:
        stamp(grid, 9, 4, ["HHH", "LM."])
    elif style == 3:
        stamp(grid, 4, 5, ["HHLLLL"])
        stamp(grid, 10, 9, ["M", "S"])
    else:
        stamp(grid, 6, 5, ["HHHL", "LLMM"])
    return grid


def pickaxe(style):
    grid = blank()
    # Diagonal wooden haft. Metal shapes differ in span, hook and thickness.
    for step in range(9):
        stamp(grid, 10 - step, 5 + step, ["vw", "w."])
    stamp(grid, 3, 12, ["u"])
    heads = [
        ["..OLLLLO...", ".OLHHLLMO..", "OLLMSSSMO..", ".OOOOSSSMO.", ".....OSSMO.", "......OSMO.", ".......OO.."],
        [".OLLLLLLO..", "OLHHLLLLMO.", "OLMMMSSSMO.", ".OOOOSSMMO.", "....ODSSMO.", ".....OOOMO.", "........OO."],
        [".OLLLLLLLO.", "OLHLLLLSSMO", "OLMSSOOOOMO", ".OOO....OMO", "........OMO", ".........OO"],
        ["...OLLLLO..", "..OLHHLLMO.", ".OLMMSSSMO.", "OLMOOOSSMO.", ".OO..OSSMO.", "......OSMO.", ".......OMO.", ".......OO.."],
    ]
    stamp(grid, 3, 1, heads[style])
    return grid


def font(size):
    return ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", size)


def block_view(top, side):
    view = Image.new("RGBA", (144, 144), (0, 0, 0, 0))
    draw = ImageDraw.Draw(view)
    for tile, origin, across, down, shade in [
        (side, (8, 40), (4, 2), (0, 4), 0.80),
        (side, (72, 72), (4, -2), (0, 4), 0.63),
        (top, (72, 8), (4, 2), (-4, 2), 1.0),
    ]:
        for y in range(16):
            for x in range(16):
                px = origin[0] + x * across[0] + y * down[0]
                py = origin[1] + x * across[1] + y * down[1]
                points = [(px, py), (px + across[0], py + across[1]),
                          (px + across[0] + down[0], py + across[1] + down[1]),
                          (px + down[0], py + down[1])]
                color = tuple(int(channel * shade) for channel in tile.getpixel((x, y))[:3])
                draw.polygon(points, fill=(*color, 255))
    return view


def main():
    if OUT.exists():
        raise SystemExit(f"Refusing to overwrite existing review: {OUT}")
    OUT.mkdir(parents=True)
    spec = importlib.util.spec_from_file_location("pixel_workbench", TOOL / "scripts/workbench.py")
    workbench = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(workbench)
    # Session-only workspace binding. Keep the global tool config untouched.
    cfg = workbench.settings()
    cfg.update(output_root=str(LAB), python=sys.executable)
    workbench.settings = lambda: cfg
    groups = [
        ("grass_top", "草地顶面", "block", GRASS, grass),
        ("grass_side", "草地侧面", "block", {**DIRT, **GRASS}, grass_side),
        ("stone", "石头", "block", STONE, stone),
        ("ore", "始源钢矿", "block", {**STONE, **STEEL}, ore),
        ("ingot", "始源钢锭", "item", STEEL, ingot),
        ("pickaxe", "始源钢镐", "item", STEEL, pickaxe),
    ]
    for name, title, kind, palette, painter in groups:
        recipe = {"name": title, "kind": kind, "size": 16,
                  "brief": "原生16像素，左上光源，四种结构差异，限制对比与纹理密度。草色为最终配色预览，集成时另处理染色。",
                  "references": ["项目当前草方块与始源钢贴图：仅对比", "早期原版石头与铁工具：仅分析像素密度，不提取复制"],
                  "palette": palette,
                  "candidates": [{"id": f"candidate_{i+1}", "label": LABELS[i],
                                  "design": f"{LABELS[i]}：布局和外轮廓独立设计",
                                  "pixels": ["".join(row) for row in painter(i)]} for i in range(4)]}
        path = OUT / f"{name}.recipe.json"
        path.write_text(json.dumps(recipe, ensure_ascii=False, indent=2), encoding="utf-8")
        workbench.render(path, OUT / name, "blockpixel")

    board = Image.new("RGB", (1120, 1110), "#202925")
    draw = ImageDraw.Draw(board)
    draw.text((20, 12), "旧世界重绘候选 · 四列各是一套风格", font=font(25), fill="#E5E6D5")
    captions = ["草地（顶面与侧面）", "石头连续铺设", "矿点结构", "钢锭形状", "镐头与木柄"]
    for i in range(4):
        x = i * 280
        draw.text((x + 20, 58), f"{i+1}  {LABELS[i]}", font=font(21), fill="#D0C18E")
        load = lambda group: Image.open(OUT / group / f"candidate_{i+1}.png").convert("RGBA")
        top, side = load("grass_top"), load("grass_side")
        top_preview = top.resize((128, 128), Image.Resampling.NEAREST)
        side_preview = side.resize((128, 128), Image.Resampling.NEAREST)
        board.paste(top_preview, (x + 10, 116))
        board.paste(side_preview, (x + 142, 116))
        tile = Image.new("RGBA", (48, 48))
        st = load("stone")
        for yy in range(3):
            for xx in range(3):
                tile.paste(st, (xx * 16, yy * 16))
        board.paste(tile.resize((192, 192), Image.Resampling.NEAREST), (x + 44, 318))
        for row, group in [(2, "ore"), (3, "ingot"), (4, "pickaxe")]:
            icon = load(group).resize((144, 144), Image.Resampling.NEAREST)
            board.paste(icon, (x + 68, 570 + (row - 2) * 170), icon)
    for row, title in enumerate(captions):
        y = [88, 288, 540, 710, 880][row]
        for i in range(4):
            draw.text((i * 280 + 20, y), title, font=font(16), fill="#AAB7A7")
    board.save(OUT / "overhaul_comparison.png")
    cubes = Image.new("RGB", (880, 270), "#202925")
    cube_draw = ImageDraw.Draw(cubes)
    cube_draw.text((20, 10), "草方块立体预览（示意光照，非游戏截图）", font=font(21), fill="#E5E6D5")
    for index in range(4):
        top = Image.open(OUT / "grass_top" / f"candidate_{index+1}.png").convert("RGBA")
        side = Image.open(OUT / "grass_side" / f"candidate_{index+1}.png").convert("RGBA")
        cube = block_view(top, side)
        cubes.paste(cube, (index * 220 + 38, 70), cube)
        cube_draw.text((index * 220 + 30, 228), f"{index+1}  {LABELS[index]}", font=font(19), fill="#D0C18E")
    cubes.save(OUT / "grass_blocks.png")
    print(f"Review sheet: {OUT / 'overhaul_comparison.png'}")


if __name__ == "__main__":
    main()
