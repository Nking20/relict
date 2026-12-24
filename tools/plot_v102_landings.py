"""Plot logged native NeoForge terrain samples, not a Minecraft screenshot.

Usage: python tools/plot_v102_landings.py <GameTest log> <output.png>
Requires Pillow. The output is explicitly a generator sampling diagram.
"""
from __future__ import annotations

import argparse
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

POINT = r"(-?\d+,\s*-?\d+,\s*-?\d+)"
TERRAIN = re.compile(
    r"RELICT_V102_TERRAIN case=([A-Z]+) seed=(-?\d+) origin=" + POINT
    + r" dry=(\d+)/49 connected=(\d+)/49 relief=(\d+) candidate=" + POINT
    + r" dry=(\d+)/49 connected=(\d+)/49 relief=(\d+) side=7 stride=(\d+)"
    + r" planner_ms=([\d.]+) start_grid=([CLW/]+) selected_grid=([CLW/]+)"
)
COLORS = {"C": "#82b38b", "L": "#577e71", "W": "#367ca5"}
NAMES = {
    "OCEAN": "Open ocean",
    "ISLAND": "Offshore island",
    "HILLS": "Hilly land",
    "CONTINENT": "Continuous land",
}


def font(size: int, bold: bool = False):
    stem = "DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"
    try:
        return ImageFont.truetype(stem, size)
    except OSError:
        try:
            return ImageFont.truetype("/usr/share/fonts/truetype/dejavu/" + stem, size)
        except OSError:
            return ImageFont.load_default()


def draw_map(draw, x: int, y: int, grid: str):
    rows = grid.rstrip("/").split("/")
    if len(rows) != 7 or any(len(r) != 7 for r in rows):
        raise ValueError(f"Malformed 7 by 7 terrain sample: {grid!r}")
    draw.rounded_rectangle((x - 3, y - 3, x + 113, y + 113), radius=4, fill="#59656d")
    for j, row in enumerate(rows):
        for i, value in enumerate(row):
            left, top = x + 16 * i, y + 16 * j
            draw.rectangle((left, top, left + 14, top + 14), fill=COLORS[value])
    left, top = x + 48, y + 48
    draw.rectangle((left, top, left + 14, top + 14), outline="#fce39c", width=2)
    return "".join(rows)


def collect(text: str):
    out = {}
    for match in TERRAIN.finditer(text):
        v = match.groups()
        if v[0] not in NAMES:
            continue
        for start, dry, connected in [(v[12], v[3], v[4]), (v[13], v[7], v[8])]:
            if (start.count("C") != int(connected)
                    or start.count("C") + start.count("L") != int(dry)):
                raise ValueError(f"Land counts and cells disagree: {start}")
        out[v[0]] = v
    return out


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("log", type=Path)
    parser.add_argument("out", type=Path)
    args = parser.parse_args()
    cases = collect(args.log.read_text(encoding="utf-8", errors="replace"))
    if not cases:
        raise SystemExit("No actual RELICT_V102_TERRAIN sample records found.")
    panel_h = 153
    image = Image.new("RGB", (896, 144 + panel_h * len(cases) + 37), "#18232d")
    d = ImageDraw.Draw(image)
    fg, muted, gold = "#e8f0ee", "#b7c4cb", "#fce39c"
    d.text((37, 28), "Relict v102 | Old World landing survey", fill=fg, font=font(27, True))
    d.text((38, 67), "Native fixed-seed sampling diagram. Not a Minecraft screenshot.", fill=muted, font=font(16))
    for i, (key, label) in enumerate([("C", "Connected dry land"), ("L", "Other dry land"), ("W", "Wet")]):
        x = (38, 253, 443)[i]
        d.rectangle((x, 103, x + 13, 116), fill=COLORS[key])
        d.text((x + 22, 101), label, fill=fg, font=font(15))
    d.text((542, 101), "Gold box = surveyed center", fill=gold, font=font(15))
    for i, (_, row) in enumerate(sorted(cases.items(), key=lambda z: list(NAMES).index(z[0]))):
        case, seed, origin, dry, net, relief, target, new_dry, new_net, new_relief, stride, ms, before, after = row
        y = 135 + i * panel_h
        d.rounded_rectangle((25, y, 871, y + 143), radius=9, fill="#253644")
        d.text((43, y + 15), NAMES[case], fill=fg, font=font(19, True))
        d.text((43, y + 47), f"Seed {seed}", fill=muted, font=font(14))
        d.text((43, y + 70), f"Grid step {stride} blocks", fill=muted, font=font(14))
        d.text((43, y + 94), f"Plan {ms} ms", fill=gold, font=font(14))
        for x, name, point, ld, lc, rr, grid in [
            (246, "Initial center", origin, dry, net, relief, before),
            (559, "Selected candidate", target, new_dry, new_net, new_relief, after),
        ]:
            draw_map(d, x, y + 15, grid)
            d.text((x + 126, y + 18), name, fill=fg, font=font(15, True))
            d.text((x + 126, y + 44), point, fill=muted, font=font(13))
            d.text((x + 126, y + 68), f"Dry: {ld}/49", fill=muted, font=font(13))
            d.text((x + 126, y + 90), f"Connected: {lc}/49", fill=gold, font=font(13))
            d.text((x + 126, y + 112), f"Dry relief: {rr} blocks", fill=muted, font=font(13))
    d.text((37, image.height - 36),
           "Maps use the logged 7 x 7 terrain probes; actual standing and portal safety are tested separately.",
           fill=muted, font=font(13))
    args.out.parent.mkdir(parents=True, exist_ok=True)
    image.save(args.out, optimize=True)


if __name__ == "__main__":
    main()
