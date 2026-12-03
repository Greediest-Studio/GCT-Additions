"""Draw the spellplague's craggy blue-gray landscape on an original 16-pixel grid."""

import json
from math import sqrt
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/gct_additions"
BLOCKS = ASSETS / "textures/blocks"
PREVIEWS = ROOT / "build/plague-landscape-previews"
MOD = "gct_additions:"
PALETTES = {
    "stone": ((20, 27, 38), (29, 38, 51), (39, 49, 63), (50, 62, 76), (65, 78, 91)),
    "bog": ((18, 26, 35), (27, 37, 46), (36, 48, 57), (48, 61, 69), (62, 76, 81)),
    "shale": ((17, 25, 37), (26, 36, 50), (36, 48, 64), (48, 62, 79), (62, 79, 94)),
    "far": ((13, 22, 37), (23, 35, 53), (35, 49, 70), (48, 64, 87), (65, 83, 105)),
    "spine": ((7, 14, 25), (13, 23, 37), (22, 35, 50), (34, 50, 66), (49, 68, 83)),
    "rubble": ((19, 27, 39), (29, 39, 52), (41, 52, 67), (55, 68, 83), (72, 86, 99)),
    "ash": ((22, 29, 40), (29, 37, 49), (36, 45, 57), (44, 54, 65), (56, 65, 76)),
}
GLOW = ((21, 79, 139), (30, 127, 192), (56, 179, 230), (104, 222, 250), (185, 248, 255))


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")


def save(name, image):
    BLOCKS.mkdir(parents=True, exist_ok=True)
    image.save(BLOCKS / (name + ".png"))
    return image


def rock(seed, palette="stone", layered=False, vertical=False):
    rng = Random(seed)
    colors = PALETTES[palette]
    centers = [(rng.randrange(16), rng.randrange(16), rng.randrange(1, 4)) for _ in range(12)]
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            distances = sorted((min(abs(x - px), 16 - abs(x - px)) ** 2
                                + min(abs(y - py), 16 - abs(y - py)) ** 2, py, tone)
                               for px, py, tone in centers)
            nearest, second = distances[:2]
            tone = nearest[2]
            if sqrt(second[0]) - sqrt(nearest[0]) < .60:
                tone = 0
            elif (y - nearest[1]) % 16 < 2:
                tone = min(4, tone + 1)
            if layered:
                band = (y + x // 5 + seed) % 6
                tone = max(0, tone - 1) if band == 5 else min(4, tone + 1) if band == 0 else tone
            if vertical:
                band = (x + y // 5 + seed) % 7
                tone = (0, 1, 2, 3, 4, 2, 1)[band]
                if (y + seed + x // 3) % 7 == 0:
                    tone = max(0, tone - 1)
            noise = rng.choice((-2, 0, 0, 0, 2))
            color = tuple(max(0, min(255, value + noise)) for value in colors[tone])
            image.putpixel((x, y), (*color, 255))
    return image


def vein(image, seed, *, strong=False, length=16, start=None):
    rng = Random(seed)
    x = rng.randrange(3, 13) if start is None else start
    y0 = 0 if length >= 16 else rng.randrange(1, 16 - length)
    path = []
    for offset in range(length):
        y = y0 + offset
        if offset % 2:
            x = max(1, min(14, x + rng.choice((-1, 0, 1))))
        path.append((x, y))
    if strong:
        for x, y in path:
            for nx in (x - 1, x + 1):
                image.putpixel((nx, y), (11, 35, 60, 255))
    for index, (x, y) in enumerate(path):
        tone = (2, 3, 2, 4, 3, 2)[index % 6] if strong else (0, 1, 2, 1)[index % 4]
        image.putpixel((x, y), (*GLOW[tone], 255))
    if len(path) > 7:
        bx, by = path[len(path) // 2]
        direction = -1 if bx > 8 else 1
        for branch in range(1, 5 if strong else 3):
            px, py = bx + branch * direction, by + branch // 2
            if 0 <= px < 16 and py < 16:
                image.putpixel((px, py), (*GLOW[2 if strong else 0], 255))


def rune(image, x, y, *, strong=False):
    # A broken, angular spiral is kept small enough to read as a scar in the rock.
    points = ((0, 2), (0, 1), (1, 0), (2, 0), (3, 1), (3, 2), (2, 3), (1, 3), (1, 2), (2, 2))
    for index, (dx, dy) in enumerate(points):
        if 0 <= x + dx < 16 and 0 <= y + dy < 16:
            image.putpixel((x + dx, y + dy), (*GLOW[(2 if strong else 0) + (index % 4 == 1)], 255))


def textures():
    tiles = []
    configs = (
        ("plagued_warprack", 313, "stone", False, 6),
        ("plagued_bog_crust", 419, "bog", False, 4),
        ("plagued_bog_crust_side", 421, "bog", True, 4),
        ("plagued_rift_shale", 527, "shale", True, 7),
        ("plagued_farstone", 631, "far", False, 8),
        ("arcane_ash", 733, "ash", False, 3),
    )
    for name, seed, palette, layered, length in configs:
        image = rock(seed, palette, layered)
        vein(image, seed + 1, length=length)
        if palette == "far": rune(image, 10, 9)
        tiles.append((name, save(name, image)))
    spine = rock(839, "spine", vertical=True)
    vein(spine, 841, strong=True, start=4)
    vein(spine, 843, strong=True, start=12)
    tiles.append(("plague_spine_rock", save("plague_spine_rock", spine)))
    top = rock(857, "spine")
    vein(top, 859, length=10, strong=True)
    tiles.append(("plague_spine_rock_top", save("plague_spine_rock_top", top)))
    tip = rock(863, "spine", vertical=True)
    vein(tip, 869, strong=True, start=5)
    vein(tip, 871, strong=True, start=12)
    rune(tip, 8, 9, strong=True)
    tiles.append(("plague_spine_tip", save("plague_spine_tip", tip)))
    rubble = rock(877, "rubble")
    vein(rubble, 881, length=5)
    tiles.append(("plague_rubble", save("plague_rubble", rubble)))
    ground = rock(887, "shale", layered=True)
    vein(ground, 907, length=11)
    rune(ground, 2, 9)
    tiles.append(("plague_scarred_ground", save("plague_scarred_ground", ground)))
    return tiles


def element(start, end, *, texture="all", top="all", bottom=False):
    faces = {side: {"texture": "#" + (top if side == "up" else texture)}
             for side in ("north", "south", "east", "west", "up", "down")}
    if bottom:
        faces["down"]["cullface"] = "down"
    return {"from": list(start), "to": list(end), "faces": faces}


def models():
    ids = ("plague_spine_rock", "plague_spine_tip", "plague_rubble", "plague_scarred_ground")
    for name in ids:
        model = MOD + name
        if name == "plague_spine_tip":
            variants = {"facing=" + facing: {"model": model, "y": angle}
                        for facing, angle in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}
        else:
            variants = {"normal": [{"model": model, "y": angle} for angle in (0, 90, 180, 270)]}
        write_json(ASSETS / "blockstates" / (name + ".json"), {"variants": variants})
        write_json(ASSETS / "models/item" / (name + ".json"), {"parent": MOD + "block/" + name})
    write_json(ASSETS / "models/block/plague_spine_rock.json", {
        "parent": "block/cube_bottom_top", "textures": {
            "bottom": MOD + "blocks/plague_spine_rock_top", "top": MOD + "blocks/plague_spine_rock_top",
            "side": MOD + "blocks/plague_spine_rock"}})
    write_json(ASSETS / "models/block/plague_scarred_ground.json", {
        "parent": "block/cube_all", "textures": {"all": MOD + "blocks/plague_scarred_ground"}})
    write_json(ASSETS / "models/block/plague_spine_tip.json", {
        "parent": "block/block", "ambientocclusion": False,
        "textures": {"all": MOD + "blocks/plague_spine_tip", "top": MOD + "blocks/plague_spine_rock_top",
                     "particle": MOD + "blocks/plague_spine_rock"},
        "elements": [element((2, 0, 3), (14, 4, 15), top="top", bottom=True),
                     element((4, 4, 4), (12, 9, 12)), element((5, 9, 3), (11, 13, 9)),
                     element((7, 13, 3), (9, 16, 5))]})
    write_json(ASSETS / "models/block/plague_rubble.json", {
        "parent": "block/block", "textures": {"all": MOD + "blocks/plague_rubble", "particle": MOD + "blocks/plague_rubble"},
        "elements": [element((1, 0, 2), (9, 5, 10), bottom=True),
                     element((8, 0, 6), (15, 3, 14), bottom=True),
                     element((3, 0, 10), (7, 6, 15), bottom=True)]})


def contact_sheet(tiles):
    PREVIEWS.mkdir(parents=True, exist_ok=True)
    width, height = 4 * 240, 3 * 275
    sheet = Image.new("RGB", (width, height), (15, 22, 34))
    draw = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 13)
    except OSError:
        font = ImageFont.load_default()
    for index, (name, tile) in enumerate(tiles):
        x, y = index % 4 * 240 + 8, index // 4 * 275 + 8
        sheet.paste(tile.convert("RGB").resize((224, 224), Image.Resampling.NEAREST), (x, y))
        draw.text((x, y + 231), name, font=font, fill=(163, 207, 228))
    sheet.save(PREVIEWS / "landscape_texture_sheet.png")


if __name__ == "__main__":
    tiles = textures()
    models()
    contact_sheet(tiles)
    print(f"Drew {len(tiles)} original 16x16 tiles and four landscape block models.")
