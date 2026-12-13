"""Author original standard 64x64 wide-player skins and an offline UV preview."""
from argparse import ArgumentParser
from pathlib import Path
from PIL import Image, ImageDraw, ImageColor

ROOT = Path(__file__).resolve().parents[1]
PREVIEW = ROOT / "build/tmp/prim-human-skins"
TEXTURES = ROOT / "src/main/resources/assets/relict/textures/entity"
PALETTES = {
    "human_traveler": ("#a76a48", "#43302a", "#575b37", "#976238", "#3d4443", "#b19563", "scarf"),
    "human_roamer": ("#9b644b", "#211d24", "#66516a", "#8a8071", "#424652", "#a18c8a", "wrap"),
    "human_resident": ("#cf9870", "#60402b", "#a37c4b", "#6d4932", "#544032", "#c7a274", "apron"),
    "human_caretaker": ("#885b43", "#3c312b", "#536e77", "#b1a18a", "#414450", "#9a7752", "vest"),
    "low_head_steve": ("#745343", "#291f1d", "#286d70", "#3f8583", "#363e60", "#244650", "shadow"),
}


def tone(color, d):
    return tuple(max(0, min(255, c+d)) for c in ImageColor.getrgb(color)) + (255,)


def skin(colors):
    skin, hair, shirt, cloth, pants, accent, cut = colors
    im = Image.new("RGBA", (64, 64))
    draw = ImageDraw.Draw(im)

    def cube(u, v, w, h, d, design):
        for face, x, y, a, b in (
            ("top", u+d, v, w, d), ("bottom", u+d+w, v, w, d),
            ("right", u, v+d, d, h), ("front", u+d, v+d, w, h),
            ("left", u+d+w, v+d, d, h), ("back", u+d+w+d, v+d, w, h),
        ):
            light = {"top": 5, "bottom": -15, "front": 0, "back": -6, "right": -9, "left": -5}[face]
            for j in range(b):
                for i in range(a):
                    base, shade = design(face, i, j, a, b)
                    # Only broad shading, seams and sparse clustered highlights.
                    draw.point((x+i, y+j), fill=tone(base, light+shade))

    def head(f, x, y, w, h):
        if cut == "shadow" and f == "front" and y > 0:
            return ("#1b181a" if y < 6 else "#242020", 3 if x == 0 or x == 7 else 0)
        if f == "top" or y < (2 if f == "front" else 4) or (f == "back" and y < 7):
            return hair, 5 if x in (2, 3) else 0
        if f == "front" and y == 4 and x in (1, 2, 5, 6):
            return ("#d7d2bf" if x in (1, 6) else "#413e3a", 0)
        if f == "front" and y == 6 and x in (3, 4):
            return skin, -17
        if f == "front" and y == 5 and x in (3, 4):
            return skin, 8
        return skin, 4 if x in (2, 3, 4) else -2

    def torso(f, x, y, w, h):
        if y == 10 and cut != "shadow":
            return "#4c3930", 12 if x == w//2 else 0
        if f == "front":
            if cut == "scarf" and (y < 2 or (x in (2, 3) and y < 5)):
                return accent, -2*y
            if cut == "wrap" and 2 <= y <= 8 and x in (min(y-1, 6), min(y, 7)):
                return cloth, 0
            if cut == "apron" and ((x in (1, 6) and y < 5) or (2 <= x <= 5 and y >= 4)):
                return cloth, 10 if x == 2 else 0
            if cut == "vest" and x in (3, 4):
                return cloth, 0 if y % 3 else -10
            if cut == "shadow" and x in (3, 4) and y < 2:
                return skin, -12
        if f == "back" and cut == "scarf" and 2 <= x <= 5 and 3 <= y <= 8:
            return "#64503a", 8 if x in (2, 5) else 0
        return shirt, 5 if x in (1, 2) else -4 if x == w-1 else 0

    def arm(f, x, y, w, h):
        if y < (5 if cut in ("wrap", "vest") else 4):
            return (cloth if cut in ("vest", "apron") else shirt), 5 if x == 1 else 0
        if y in (8, 9) and cut == "wrap":
            return cloth, -5 if y == 9 else 0
        return skin, 5 if x == 1 else -3

    def leg(f, x, y, w, h):
        if y >= 9:
            return "#393332", -8 if y == 11 else 4
        return pants, 6 if x == 1 or y == 3 else -3 if x == 3 else 0

    cube(0, 0, 8, 8, 8, head)
    cube(16, 16, 8, 12, 4, torso)
    cube(40, 16, 4, 12, 4, arm)
    cube(32, 48, 4, 12, 4, arm)
    cube(0, 16, 4, 12, 4, leg)
    cube(16, 48, 4, 12, 4, leg)
    return im


def figure(im, side):
    out = Image.new("RGBA", (20, 36))
    for (x, y, w, h), at in (
        (((8, 8, 8, 8) if side == "front" else (24, 8, 8, 8)), (6, 2)),
        (((20, 20, 8, 12) if side == "front" else (32, 20, 8, 12)), (6, 10)),
        (((44, 20, 4, 12) if side == "front" else (52, 20, 4, 12)), (2, 10)),
        (((36, 52, 4, 12) if side == "front" else (44, 52, 4, 12)), (14, 10)),
        (((4, 20, 4, 12) if side == "front" else (12, 20, 4, 12)), (6, 22)),
        (((20, 52, 4, 12) if side == "front" else (28, 52, 4, 12)), (10, 22)),
    ):
        out.paste(im.crop((x, y, x+w, y+h)), at)
    return out.resize((100, 180), Image.Resampling.NEAREST)


def main():
    p = ArgumentParser()
    p.add_argument("--install", action="store_true")
    args = p.parse_args()
    PREVIEW.mkdir(parents=True, exist_ok=True)
    sheet = Image.new("RGBA", (len(PALETTES)*114, 390), "#373c43")
    for i, (name, colors) in enumerate(PALETTES.items()):
        im = skin(colors)
        im.save(PREVIEW / (name + ".png"))
        if args.install:
            im.save(TEXTURES / (name + ".png"))
        for y, side in ((5, "front"), (199, "back")):
            sheet.alpha_composite(figure(im, side), (i*114+7, y))
    sheet.save(PREVIEW / "preview.png")


if __name__ == "__main__":
    main()
