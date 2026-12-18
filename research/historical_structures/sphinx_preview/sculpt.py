from collections import Counter
from pathlib import Path
from math import sqrt

import nbtlib as nbt
from PIL import Image, ImageDraw


HERE = Path(__file__).resolve().parent
STONE = 'classic_sandstone'
CUT = 'classic_cut_sandstone'
GLYPH = 'classic_chiseled_sandstone'
STAIRS = 'classic_sandstone_stairs'
SLAB = 'classic_sandstone_slab'
SHADE = 'stone'
blocks = {}


def put(x, y, z, material=STONE, **props):
    blocks[x, y, z] = (material, tuple(sorted(props.items())))


def row(left, right, y, z, material=STONE):
    for x in range(left, right + 1):
        put(x, y, z, material)


def stairs(x, y, z, facing, half='bottom'):
    put(x, y, z, STAIRS, facing=facing, half=half, shape='straight', waterlogged='false')


def slab(x, y, z):
    put(x, y, z, SLAB, type='bottom', waterlogged='false')


# The chest and forelegs narrow toward the paws. The rump stays low and rounded.
for z in range(12, 48):
    if z < 18:
        width, height = 8 + (z - 12) / 4, 10
    elif z < 30:
        width, height = 9.25, 8.7 - (z - 18) / 12
    elif z < 40:
        width, height = 9.25 + (z - 30) / 9, 7.7
    else:
        taper = sqrt(max(0.0, 1 - ((z - 39) / 9) ** 2))
        width, height = 10.25 * taper, 7.7 * taper
    for y in range(1, int(height) + 1):
        half_width = int(width * sqrt(max(0.0, 1 - ((y - 1) / height) ** 2)))
        row(11 - half_width, 11 + half_width, y, z)

for center in (5, 17):
    for z in range(19):
        width = 2 if z == 0 else (3 if z <= 12 else 4)
        top = 3 if z <= 8 else (4 if z <= 13 else 5)
        for y in range(1, top + 1):
            half_width = width - int(y == top)
            row(center - half_width, center + half_width, y, z, CUT if y == 1 and z <= 3 else STONE)
        if 4 <= z <= 10:
            slab(center, top + 1, z)
    for dx in (-2, 0, 2):
        stairs(center + dx, 2, 0, 'south')
    for dx in (-1, 1):
        blocks.pop((center + dx, 2, 0), None)

# The sculpted headdress flares over the shoulders. Two sandstone tones mark folds.
for y, left, right, front, back in [
    (9, 5, 17, 13, 22), (10, 4, 18, 12, 22), (11, 4, 18, 12, 22),
    (12, 4, 18, 12, 22), (13, 5, 17, 12, 22), (14, 5, 17, 12, 22),
    (15, 5, 17, 12, 22), (16, 5, 17, 12, 21), (17, 6, 16, 12, 21),
    (18, 7, 15, 12, 20), (19, 8, 14, 13, 19),
]:
    for z in range(front, back + 1):
        inset = int(z in (front, back) and y >= 16)
        row(left + inset, right - inset, y, z)
    if y in (10, 12, 14, 16, 18):
        for x in (*range(left, min(8, right + 1)), *range(max(15, left), right + 1)):
            if (x, y, front) in blocks:
                put(x, y, front, CUT)
        for z in range(front + 1, back):
            put(left, y, z, CUT)
            put(right, y, z, CUT)

# Face looks north. Recess the eyes behind the brow instead of outlining in black.
for y, left, right in [(10, 10, 12), (11, 9, 13), (12, 8, 14), (13, 8, 14),
                       (14, 8, 14), (15, 8, 14), (16, 8, 14), (17, 9, 13)]:
    row(left, right, y, 11, CUT)
for x in (9, 10, 12, 13):
    blocks.pop((x, 15, 11))
    put(x, 15, 12, SHADE)
    stairs(x, 16, 11, 'south', half='top')
for y in (14, 15):
    put(11, y, 10, CUT)
stairs(11, 16, 10, 'south')
for x in (8, 14):
    stairs(x, 13, 11, 'south', half='top')
for x in range(10, 13):
    stairs(x, 11, 11, 'south', half='top')
    slab(x, 12, 10)
    put(x, 17, 11, GLYPH if x == 11 else CUT)
for x in (8, 14):
    slab(x, 19, 14)

# Curl the tail around one flank, with a small tuft near the rump.
for z, left, right in [(43, 17, 20), (44, 17, 20), (45, 16, 20), (46, 15, 19),
                       (47, 13, 18), (48, 10, 16), (49, 10, 14)]:
    row(left, right, 1, z, CUT)
    row(left + 1, right - 1, 2, z)
for x in (9, 10, 11):
    put(x, 2, 48, CUT)
    slab(x, 3, 48)

# One embedded footing under the actual silhouette, following the sand rather than forming a plaza.
for x, _, z in list(blocks):
    put(x, 0, z, CUT)
blocks = {(x - 1, y, z): state for (x, y, z), state in blocks.items()}

def write_template(target):
    palette = sorted(set(blocks.values()))
    states = []
    for material, properties in palette:
        state = nbt.Compound({'Name': nbt.String(f'relict:{material}')})
        if properties:
            state['Properties'] = nbt.Compound({k: nbt.String(v) for k, v in properties})
        states.append(state)
    indices = {state: i for i, state in enumerate(palette)}
    ordered = sorted(blocks.items(), key=lambda item: (item[0][1], item[0][2], item[0][0]))
    template = nbt.File({
        'DataVersion': nbt.Int(3955),
        'size': nbt.List[nbt.Int]([21, 20, 50]),
        'palette': nbt.List[nbt.Compound](states),
        'blocks': nbt.List[nbt.Compound]([
            nbt.Compound({'pos': nbt.List[nbt.Int](pos), 'state': nbt.Int(indices[state])})
            for pos, state in ordered
        ]),
        'entities': nbt.List[nbt.Compound]([]),
    })
    template.save(target, gzipped=True)


def render(target):
    colors = {STONE: (204, 190, 142), CUT: (189, 174, 126), GLYPH: (176, 158, 112),
              SLAB: (205, 191, 143), STAIRS: (194, 179, 132), SHADE: (129, 126, 113)}
    canvas = Image.new('RGB', (1040, 505), (207, 220, 223))
    draw = ImageDraw.Draw(canvas)

    def project(x, y, z):
        return (180 + 12*x + 9*z, 359 + 6*x - 3*z - 11*y)

    def polygon(points, color, light=1):
        fill = tuple(int(channel * light) for channel in color)
        draw.polygon([project(*p) for p in points], fill=fill)

    polygon([(-12, 0, -18), (39, 0, -18), (39, 0, 62), (-12, 0, 62)], (225, 210, 171))
    for x, y, z in sorted(blocks, key=lambda p: (p[2] - p[0] - p[1], p[2]), reverse=True):
        if y == 0:
            continue
        material, props = blocks[x, y, z]
        shade = 0.97 + ((x*137 + y*73 + z*31) % 7) * 0.01
        color = tuple(round(channel * shade) for channel in colors[material])
        top = y + (0.5 if material == SLAB else 1)
        if (x + 1, y, z) not in blocks:
            polygon([(x+1,y,z), (x+1,y,z+1), (x+1,top,z+1), (x+1,top,z)], color, .81)
        if (x, y, z-1) not in blocks:
            polygon([(x,y,z), (x+1,y,z), (x+1,top,z), (x,top,z)], color, .94)
        if (x, y+1, z) not in blocks:
            polygon([(x,top,z), (x+1,top,z), (x+1,top,z+1), (x,top,z+1)], color, 1.09)
    canvas.save(target)


if __name__ == '__main__':
    for axis, extent in enumerate((21, 20, 50)):
        assert min(pos[axis] for pos in blocks) == 0
        assert max(pos[axis] for pos in blocks) == extent - 1
    write_template(HERE / 'sphinx.nbt')
    render(HERE / 'sphinx-preview.png')
    print(Counter(material for material, _ in blocks.values()))
