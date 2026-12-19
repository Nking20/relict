"""Draw the Relict field notebook and chapter stamps from original pixel shapes.

Run from the project root with Pillow installed. The game does not need Pillow.
The frontispiece is an illustration, not a captured game view.
"""
from pathlib import Path
from random import Random
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/relict/textures"
GUI = ROOT / "gui/field_guide"
GUI.mkdir(parents=True, exist_ok=True)
(ROOT / "item").mkdir(parents=True, exist_ok=True)
STAMPS = {
    "entrance": (["..yyyy..",".yccccy.","yc....cy","yc.y..cy","yc..y.cy","yc....cy","yc....cy","yy.yyyyy"], "#284e4b"),
    "geography": (["..y...c.","..cc..c.","..cc.cyc",".cyyc..c",".cc.cccc","cyyycc.y","ccccccyy","..yyyy.."], "#485247"),
    "survey": (["...yy...","..cyyc..","..c..c..","..c..c..","yc....cy","cccccccc",".yyyyyy.","..c..c.."], "#594d42"),
    "residents": (["..yyyy..",".yccccy.","yc..cccy","ycycyccy","yc....cy","ycyyyccy",".yccccy.","..yyyy.."], "#4c4b52"),
    "relics": (["..cccc..",".cyyyy..","cy....y.","cy..cyc.","cy.c..c.","cyc.y.c.",".c.yyyc.","..ccccc."], "#4d4658"),
    "technology": (["..c.cc..",".cyycyc.","cy.c..yc","yc.cy.cy","yc.yc.cy","cy..c.yc",".cyycyc.","..cc.c.."], "#4d524a"),
    "souvenirs": (["...yy...","..cyyc..",".cy..yc.","cy....yc","cy....yc","cyyyyyyc","..cccc..","........"], "#69513d"),
    "potato": ([".....cy.","....cy..","..yyycc.",".yccyyy.","ycyyyycy","yc.cy.c.","ycyyc.c.",".yyyyc.."], "#53613e"),
    "history": (["..yyyyy.","..ycccy.",".yyyycy.",".yccycy.","yyyyycy.","ycycyyy.","yccyy...","yyyy...."], "#59433d"),
}

def stamp(name, glyph, ground):
    art = Image.new("RGBA", (18, 18))
    d = ImageDraw.Draw(art)
    d.polygon([(3,1),(14,1),(16,3),(16,14),(14,16),(3,16),(1,14),(1,3)], fill="#302923")
    d.polygon([(3,2),(14,2),(15,3),(15,14),(14,15),(3,15),(2,14),(2,3)], fill="#b49a6b")
    d.rectangle((3,3,14,14), fill=ground)
    d.point([(4,4),(13,4),(4,13),(13,13)], fill="#cfba88")
    for row, line in enumerate(glyph):
        for col, c in enumerate(line):
            if c != ".":
                d.point((5+col,5+row), fill={"y":"#eadeba", "c":"#8eafad"}[c])
    art.save(GUI / f"stamp_{name}.png")

def cover():
    art=Image.new("RGBA", (32, 32))
    d=ImageDraw.Draw(art)
    d.polygon([(5,3),(23,3),(28,6),(28,25),(24,28),(5,28),(3,26),(3,5)],fill="#251d18")
    d.polygon([(8,23),(26,23),(26,25),(23,27),(7,27),(5,26),(5,24)],fill="#e6cf9c")
    d.line((7,25,25,25),fill="#ad9267")
    d.polygon([(5,4),(23,4),(27,7),(27,23),(24,25),(6,25),(4,24),(4,6)],fill="#293f3d")
    d.polygon([(7,5),(23,5),(26,8),(26,22),(23,24),(7,24)],fill="#3e6359")
    d.rectangle((5,6,7,23),fill="#203633")
    d.line((8,5,22,5),fill="#78927b")
    d.line((8,23,23,23),fill="#293f3d")
    d.line((8,6,8,22),fill="#ad8250")
    d.rectangle((11,8,23,20),fill="#284745")
    d.rectangle((12,9,22,19),outline="#648175")
    d.line((13,17,13,12,15,10,20,10,22,12,22,17),fill="#d9bc7c",width=1)
    d.line((13,17,22,17),fill="#d9bc7c")
    d.rectangle((16,13,19,16),fill="#203633")
    d.point([(16,13),(18,12),(20,13),(17,16),(20,15)],fill="#a6c6ac")
    d.rectangle((5,9,7,10),fill="#c7a671")
    d.rectangle((5,20,7,21),fill="#c7a671")
    d.polygon([(23,20),(26,20),(26,23),(24,24),(22,24),(22,22)],fill="#bd9258")
    d.point((24,21),fill="#ebd4a0")
    art.save(ROOT / "item/field_guide.png")

def frontispiece():
    rand=Random(4027)
    art=Image.new("RGBA",(100,100),"#e4d5ab")
    d=ImageDraw.Draw(art)
    d.rectangle((5,5,94,94),fill="#a68e62")
    d.rectangle((7,7,92,92),fill="#eddcaa")
    d.rectangle((10,10,89,89),fill="#526866")
    mask=(11,11,88,88)
    d.rectangle(mask,fill="#34494a")
    for _ in range(37):
        x,y=rand.randint(12,87),rand.randint(12,48)
        d.point((x,y),fill=rand.choice(["#668685","#a6abab","#c1bba1"]))
    d.rectangle((65,19,75,27),fill="#e7d7a9")
    d.rectangle((67,17,73,29),fill="#e7d7a9")
    d.rectangle((71,17,76,23),fill="#34494a")
    d.polygon([(11,56),(20,51),(25,51),(25,46),(33,46),(40,53),(48,53),(54,51),(61,52),(71,46),(80,49),(88,50),(88,82),(11,82)],
              fill="#4f6760")
    d.polygon([(11,63),(19,63),(19,58),(30,58),(34,60),(46,61),(54,57),(61,56),(69,60),(77,60),(88,65),(88,88),(11,88)],
              fill="#5e735c")
    d.polygon([(11,74),(20,75),(20,70),(29,70),(32,73),(40,73),(40,69),(53,69),(53,73),(63,73),(72,70),(88,77),(88,88),(11,88)],
              fill="#334e43")
    d.polygon([(30,88),(41,82),(50,75),(56,74),(53,82),(47,88)],fill="#82917a")
    d.polygon([(44,73),(44,56),(47,56),(47,48),(60,48),(60,51),(63,51),(63,73),(59,73),(59,55),(48,55),(48,73)],
              fill="#2c3131")
    d.line((47,49,59,49),fill="#a99274")
    d.rectangle((48,55,58,70),fill="#427578")
    d.line((49,69,57,61),fill="#83a99b");d.line((49,65,55,59),fill="#5d958c")
    for x,y in [(17,63),(22,59),(75,72),(82,69)]:
        d.rectangle((x,y-13,x+1,y),fill="#2c3e35")
        d.rectangle((x-2,y-8,x+3,y-5),fill="#3a5144")
        d.rectangle((x-1,y-12,x+2,y-8),fill="#3a5144")
    for _ in range(52):
        x,y=rand.randint(13,86),rand.randint(77,87)
        if not 34<x<53: d.point((x,y),fill=rand.choice(["#496252","#627561","#819174","#42584a"]))
    for x,y in [(7,7),(87,7),(7,87),(87,87)]:
        d.rectangle((x,y,x+5,y+5),fill="#ccb17d")
        d.point((x+2,y+2),fill="#756249")
    art.resize((200,200),Image.Resampling.NEAREST).save(GUI/"frontispiece.png")

if __name__=="__main__":
    for name, (glyph, ground) in STAMPS.items(): stamp(name, glyph, ground)
    cover()
    frontispiece()
