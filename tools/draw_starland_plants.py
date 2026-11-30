from pathlib import Path
import json
import random

from PIL import Image, ImageColor, ImageDraw


ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/gct_additions"


def plant_texture(strokes, flowers=(), size=(16, 16)):
    image = Image.new("RGBA", size)
    draw = ImageDraw.Draw(image)
    for points, base, edge in strokes:
        draw.line(points, fill=base, width=2)
        draw.line(points, fill=edge)
    for x, y, petal, center in flowers:
        for dx, dy, color in ((-1, 0, petal), (1, 0, petal), (0, -1, petal), (0, 1, petal), (0, 0, center)):
            draw.point((x + dx, y + dy), fill=color)
    return image


def save(image, name):
    image.save(ASSETS / "textures/blocks" / (name + ".png"))


def grass(height, seed, count):
    rng = random.Random(seed)
    strokes = []
    colors = [("#275055", "#54867c"), ("#386264", "#71a398"), ("#284750", "#4b7179"),
              ("#416d72", "#90bbad")]
    for i in range(count):
        x = rng.randrange(2, 14)
        top = height - 1 - rng.randint(height // 3, height - 2)
        tip = max(1, min(14, x + rng.randint(-4, 4)))
        base, edge = colors[i % len(colors)]
        strokes.append(([(x, height - 1), ((x + tip) // 2, (top + height) // 2), (tip, top)], base, edge))
    return plant_texture(strokes, size=(16, height))


def flower(cluster, stem, petal, center):
    strokes = [([(x + n, 15), (x, y + 4), (x, y)], *stem) for x, y, n in cluster]
    strokes += [([(x, y + 5), (x + n, y + 3)], *stem) for x, y, n in cluster]
    return plant_texture(strokes, [(x, y, petal, center) for x, y, _ in cluster])


def fern():
    strokes = [([(8, 15), (8, 8), (10, 3)], "#384b45", "#8b9e69")]
    for y in range(4, 14, 2):
        width = min(5, (y - 1) // 2)
        x = 10 if y < 8 else 8
        for sign in (-1, 1):
            leaf = [(x, y + 1), (x + sign * (width - 1), y), (x + sign * width, y - 1)]
            strokes.append((leaf, "#4a6654", "#9faf7e"))
    return plant_texture(strokes)


def crystal_tussock():
    return plant_texture([
        ([(5, 15), (3, 12), (2, 9)], "#526971", "#9bafb0"),
        ([(6, 15), (6, 11), (4, 7)], "#527888", "#a5c9c7"),
        ([(7, 15), (8, 10), (8, 6)], "#557b92", "#c4dce1"),
        ([(9, 15), (10, 11), (12, 7)], "#4a666e", "#a8bbb9"),
        ([(10, 15), (12, 13), (14, 10)], "#566679", "#879cab"),
        ([(7, 15), (9, 13), (11, 12)], "#536965", "#809891"),
    ], [(4, 7, "#91b5c6", "#d2eaed"), (12, 7, "#8daebc", "#bedcde")])


def dune_moonflower():
    image = plant_texture([
        ([(8, 15), (8, 11), (7, 7)], "#536151", "#84957a"),
        ([(8, 13), (5, 12), (4, 10)], "#5a6655", "#8f9a7e"),
        ([(8, 12), (11, 10), (12, 8)], "#5a6655", "#a4ac8a"),
    ])
    draw = ImageDraw.Draw(image)
    petals = (
        (6, ".....oo....."),
        (5, "...oppppo..."),
        (4, "..ophhhppo.."),
        (3, "..ophhlhpo.."),
        (2, "...ophhpo..."),
        (1, ".....oo....."),
    )
    colors = {"o": "#875d77", "p": "#c1818f", "h": "#eed0b5", "l": "#fff0c4"}
    for y, row in petals:
        for x, key in enumerate(row, start=2):
            if key != ".":
                draw.point((x, y + 2), fill=colors[key])
    return image


def write_json(relative, data):
    (ASSETS / relative).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def crystal_cactus():
    name = "crystal_cactus"
    rng = random.Random(6931)
    side = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(side)
    ribs = ("#302d52", "#50426e", "#685189", "#8a72a4", "#66518d", "#473762",
            "#574679", "#746096", "#9990be", "#6f69a0", "#49416d", "#574976",
            "#766297", "#675083", "#48395f", "#302d52")
    for x, color in enumerate(ribs):
        base = ImageColor.getrgb(color)
        for y in range(16):
            shade = rng.choice((-7, -3, 0, 0, 4, 7))
            side.putpixel((x, y), tuple(channel + shade for channel in base) + (255,))
    for x, y in ((3, 2), (11, 3), (7, 6), (14, 8), (2, 10), (10, 12), (5, 14)):
        draw.point((x, y + 1), "#353052")
        draw.point((x, y), "#b4c5e4")
        draw.point((x + 1, y - 1), "#e0e8f3")
    save(side, name + "_side")

    for face, palette in (
        ("top", ("#473862", "#8876aa", "#6d679b", "#c1c7e5", "#9f94bf")),
        ("bottom", ("#352d4f", "#55466d", "#65527b", "#86739d", "#745f8c")),
    ):
        cap = Image.new("RGBA", (16, 16))
        cap_pixels = cap.load()
        colors = [ImageColor.getcolor(color, "RGBA") for color in palette]
        for y in range(16):
            for x in range(16):
                dx, dy = abs(2 * x - 15), abs(2 * y - 15)
                distance = max(dx, dy) + min(dx, dy) // 2
                if distance > 15:
                    tone = 0
                elif distance >= 12:
                    tone = 1
                elif distance < 5:
                    tone = 3
                else:
                    tone = 4 if abs(dx - dy) <= 2 or min(dx, dy) <= 1 else 2
                cap_pixels[x, y] = colors[tone]
        save(cap, f"{name}_{face}")

    textures = {face: f"gct_additions:blocks/{name}_{face}" for face in ("side", "top", "bottom")}
    textures["particle"] = textures["side"]
    write_json(f"blockstates/{name}.json", {"variants": {"normal": {"model": f"gct_additions:{name}"}}})
    write_json(f"models/block/{name}.json", {"parent": "block/cactus", "textures": textures})
    write_json(f"models/item/{name}.json", {"parent": f"gct_additions:block/{name}"})


def models(name, halves=()):
    for part in halves or ("",):
        model = name + ("_" + part if part else "")
        write_json(f"models/block/{model}.json",
                   {"parent": "block/cross", "textures": {"cross": f"gct_additions:blocks/{model}"}})
    variants = {f"half={part}": {"model": f"gct_additions:{name}_{part}"} for part in halves}
    write_json(f"blockstates/{name}.json", {"variants": variants or {"normal": {"model": f"gct_additions:{name}"}}})
    texture = name + ("_lower" if halves else "")
    write_json(f"models/item/{name}.json",
               {"parent": "item/generated", "textures": {"layer0": f"gct_additions:blocks/{texture}"}})


if __name__ == "__main__":
    save(grass(16, 91873, 10), "starland_shortgrass")
    tall = grass(32, 18986, 12)
    save(tall.crop((0, 16, 16, 32)), "starland_tallgrass_lower")
    save(tall.crop((0, 0, 16, 16)), "starland_tallgrass_upper")
    save(flower([(4, 7, 2), (8, 4, 1), (12, 8, -3)], ("#354e53", "#59877b"), "#accdff", "#fff3c6"), "diffusa")
    save(flower([(5, 8, 2), (8, 5, 0), (11, 7, -2)], ("#394756", "#65887e"), "#c582ba", "#ffe1ae"), "metera")
    save(fern(), "luna_fern")
    save(crystal_tussock(), "crystal_tussock")
    save(dune_moonflower(), "dune_moonflower")
    for name in ("starland_shortgrass", "diffusa", "metera", "luna_fern", "crystal_tussock", "dune_moonflower"):
        models(name)
    models("starland_tallgrass", ("lower", "upper"))
    crystal_cactus()
