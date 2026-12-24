#!/usr/bin/env python3
"""Relict-authored procedural balloon pixel assets. No Education Edition image input."""
import argparse
from pathlib import Path
from math import cos, sin, pi
import json
import re
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/relict"
RECIPES = ROOT / "src/main/resources/data/relict/recipe"
PALETTE = ROOT / "src/main/java/com/foam/relict/addition/balloon/BalloonPalette.java"
RENDERER = ROOT / "src/main/java/com/foam/relict/client/BalloonRenderer.java"
NAMES = ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan",
         "purple", "blue", "brown", "green", "red", "black")
ZH = ("白色", "橙色", "品红色", "淡蓝色", "黄色", "黄绿色", "粉红色", "灰色", "淡灰色", "青色", "紫色",
      "蓝色", "棕色", "绿色", "红色", "黑色")
COLORS = [tuple(bytes.fromhex(code)) for code in re.findall(r"0x([0-9A-F]{6})", PALETTE.read_text())]
ICON_ROWS = ((5,9),(3,11),(2,12),(2,13),(2,13),(2,13),(2,13),(2,12),(3,12),(4,11),(5,10),(6,9),(7,8))


def shade(rgb, brightness, highlight=0):
    return tuple(min(255, round((x * brightness) * (1 - highlight) + 255 * highlight)) for x in rgb)


def icon(rgb):
    image = Image.new("RGBA", (16, 16))
    for y, (lo, hi) in enumerate(ICON_ROWS):
        for x in range(lo, hi+1):
            edge = x in (lo, hi)
            if y == 0 or edge:
                tone = .67 if x < 7 else .53
                white = .12 if x < 5 else .025
            elif x <= 6 and y <= 5:
                tone, white = .99, .30 if x <= 5 and y <= 4 else .14
            else:
                tone = 1 - .024 * y - .018 * max(0, x - 6) + (.06 if x <= 5 else 0)
                white = .10 if x <= 5 else .015
            image.putpixel((x, y), (*shade(rgb, tone, white), 255))
    d = ImageDraw.Draw(image)
    d.point((8,13), fill=(216,183,126,255))
    d.point((7,14), fill=(183,145,97,255))
    d.point((7,15), fill=(132,100,62,255))
    return image


def gray_body():
    image = Image.new("RGB", (16, 16))
    for v in range(16):
        for u in range(16):
            kind = min(abs(u - 3), abs(u - 19), abs(u + 13))
            highlight = 25 if v in (3,4,5) and kind <= 2 else 10 if v < 7 and kind < 4 else 0
            tone = min(255, 226 - int(v * 1.5) + highlight + (2 if (u + v) % 3 == 0 else 0))
            image.putpixel((u,v), (tone,tone,tone))
    return image


def generate():
    for path in (ASSETS / "textures/item", ASSETS / "models/item", ASSETS / "textures/entity/balloon", RECIPES):
        path.mkdir(parents=True, exist_ok=True)
    for name,rgb in zip(NAMES,COLORS, strict=True):
        item = name+"_balloon"
        icon(rgb).save(ASSETS / f"textures/item/{item}.png")
        model = {"parent":"minecraft:item/generated","textures":{"layer0":f"relict:item/{item}"}}
        recipe = {"type":"minecraft:crafting_shapeless","category":"misc","group":"relict_balloons",
                  "ingredients":[{"item":"minecraft:lead"},{"item":"relict:toxic_resin"},{"item":f"minecraft:{name}_dye"}],
                  "result":{"id":f"relict:{item}","count":1}}
        (ASSETS / f"models/item/{item}.json").write_text(json.dumps(model, indent=2)+"\n")
        (RECIPES / f"{item}.json").write_text(json.dumps(recipe, indent=2)+"\n")
    gray_body().save(ASSETS / "textures/entity/balloon/body.png")
    string = Image.new("RGB", (4,8))
    for y in range(8):
        for x in range(4):
            string.putpixel((x,y), (181+x*14+12*(y%2),)*3)
    string.save(ASSETS / "textures/entity/balloon/string.png")


def floats(name):
    return tuple(float(s.lstrip(".")) / 10**len(s.lstrip(".")) if s.startswith(".") else float(s)
                 for s in re.search(r"double\[\] " + name + r" = \{([^}]+)\}",RENDERER.read_text())[1].strip().split(", "))


def render_proxy(draw, rgb, xpos, ypos):
    radii, heights = floats("RADII"), floats("HEIGHTS")
    facets = []
    def pos(r,y,angle):
        x,z = cos(angle)*r, sin(angle)*r
        return xpos+x*80, ypos-y*80+z*16, z
    for row in range(len(radii)-1):
        for side in range(12):
            a,b = (2*pi*side/12, 2*pi*(side+1)/12)
            p = (pos(radii[row],heights[row],a),pos(radii[row],heights[row],b),
                 pos(radii[row+1],heights[row+1],b),pos(radii[row+1],heights[row+1],a))
            tint = shade(rgb,.75+(sin((a+b)/2)*.13)+(row/len(radii))*.10,.03)
            facets.append((sum(v[2] for v in p)/4,[(v[0],v[1]) for v in p],tint))
    draw.line([(xpos,ypos),(xpos+3,ypos+20),(xpos,ypos+36)],fill=(222,197,145),width=2)
    for _,points,color in sorted(facets): draw.polygon(points,fill=color)


def preview(path):
    result = Image.new("RGB",(1120,620),(35,43,51))
    draw = ImageDraw.Draw(result)
    font = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
    try:
        heading, small = ImageFont.truetype(font,28), ImageFont.truetype(font,15)
    except OSError:
        heading = small = ImageFont.load_default()
    draw.text((32,23),"Relict · Sixteen dyed balloons",font=heading,fill="#f3e9d5")
    draw.text((32,66),"Offline artwork proof · Original Relict pixels and mesh cross-sections · Not a Minecraft screenshot",
              font=small,fill="#b5c9cc")
    for idx,(name,rgb) in enumerate(zip(NAMES,COLORS,strict=True)):
        x,y = 23+136*(idx % 8), 112+244*(idx//8)
        draw.rounded_rectangle((x,y,x+124,y+219),radius=6,fill="#33434d",outline="#5b707a")
        im=icon(rgb).resize((48,48),Image.Resampling.NEAREST)
        result.paste(im,(x+38,y+11),im)
        render_proxy(draw,rgb,x+62,y+151)
        draw.text((x+62,y+202),name.replace("_"," ").title(),font=small,fill="#ecede5",anchor="mm")
    path.parent.mkdir(parents=True,exist_ok=True)
    result.save(path)


if __name__ == "__main__":
    p=argparse.ArgumentParser()
    p.add_argument("--preview",type=Path)
    args=p.parse_args()
    generate()
    if args.preview: preview(args.preview)
