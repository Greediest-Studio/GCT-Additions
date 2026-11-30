from pathlib import Path
import json
import random

from PIL import Image, ImageDraw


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


def write_json(relative, data):
    (ASSETS / relative).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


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
    for name in ("starland_shortgrass", "diffusa", "metera", "luna_fern"):
        models(name)
    models("starland_tallgrass", ("lower", "upper"))
