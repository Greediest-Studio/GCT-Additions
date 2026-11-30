"""Draw Starland wood textures and generate their 1.12 model and recipe JSON."""

import json
import random
from pathlib import Path

from PIL import Image


ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/gct_additions"
MINECRAFT = ROOT.parents[4] / "build/rfg/minecraft-src/resources/assets/minecraft"

SPECIES = {
    "astripe": ((96, 76, 108), (170, 201, 211), (64, 86, 135), (120, 174, 210)),
    "moonstrain": ((196, 181, 174), (226, 172, 184), (114, 116, 127), (188, 162, 174)),
    "lidues": ((56, 128, 171), (141, 152, 158), (37, 79, 121), (75, 154, 159)),
    "faded_lidues": ((163, 164, 166), (112, 115, 123), (76, 82, 103), (150, 162, 173)),
}


def shade(rgb, value):
    return tuple(max(0, min(255, channel + value)) for channel in rgb) + (255,)


def draw(name, pixel):
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), pixel(x, y))
    image.save(ROOT / "textures/blocks" / f"{name}.png")


def draw_wood(name, bark, core, leaf, bright):
    rng = random.Random(name)
    grain = [rng.randrange(-15, 16) for _ in range(16)]
    plank_wood = tuple((c * 3 + b) // 4 for c, b in zip(core, bark))
    leaf_clusters = [(x, y, rng.randrange(2, 4)) for x in range(0, 16, 4) for y in range(0, 16, 4)]

    def log_side(x, y):
        groove = grain[(x + (y // 6 if x % 3 else 0)) % 16]
        if (x + y // 7) % 5 == 0:
            groove -= 13
        if name == "astripe" and (x, y) in {(1, 5), (5, 13), (8, 7), (12, 3), (13, 11)}:
            return shade(core, -24)
        return shade(bark, groove + rng.randrange(-8, 9))

    def log_top(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        radius = round((abs(x - 7) ** 3 + abs(y - 8) ** 3) ** (1 / 3))
        if edge == 0 or edge == 1 and (x + y) % 3 == 0:
            return shade(bark, rng.randrange(-16, 11))
        return shade(core, (-19, 5, -4)[radius % 3] + rng.randrange(-6, 7))

    def planks(x, y):
        row, line = divmod(y, 4)
        if line == 3:
            return shade(plank_wood, -27 + rng.randrange(-4, 5))
        if (x - 7 * row) % 16 == 0:
            return shade(plank_wood, -19)
        highlight = (9, 1, -4)[line]
        color = highlight + (row % 3 - 1) * 4 + rng.randrange(-10, 11)
        if line == 1 and (3 * x + row) % 7 == 0:
            color -= 9
        return shade(plank_wood, color)

    def leaves(x, y):
        for sx, sy, size in leaf_clusters:
            dx = min(abs(x - sx), 16 - abs(x - sx))
            dy = min(abs(y - sy), 16 - abs(y - sy))
            if dx + dy <= size and rng.random() < 0.91:
                if dx + dy < 2:
                    return shade(bright, rng.randrange(-21, 13))
                return shade(leaf, rng.randrange(-14, 17))
        return shade(leaf, -12) if rng.random() < 0.24 else (0, 0, 0, 0)

    def sapling(x, y):
        if y >= 10 and x in (7, 8) or y in (8, 9, 10) and x in (6, 9):
            return shade(bark, 9 if x % 2 else -10)
        for sx, sy, width, height in ((7, 4, 4, 3), (4, 8, 3, 2), (10, 7, 3, 3)):
            if abs(x - sx) * height + abs(y - sy) * width <= width * height:
                return shade(bright if y <= sy else leaf, rng.randrange(-18, 10))
        return (0, 0, 0, 0)

    def vines(x, y):
        hanging = 3 + (y // 4) % 2, 10 - (y // 5) % 2, 14 - (y // 3) % 2
        distance = min(abs(x - stem) for stem in hanging)
        if distance == 0:
            return shade(leaf, rng.randrange(5, 23))
        if distance == 1 and rng.random() < 0.62 or distance == 2 and y % 4 == 0:
            return shade(bright, rng.randrange(-20, 4))
        return (0, 0, 0, 0)

    draw(f"{name}_log_side", log_side)
    draw(f"{name}_log_top", log_top)
    draw(f"{name}_plank", planks)
    draw(f"{name}_leaves", leaves)
    draw(f"{name}_sapling", sapling)
    if name.endswith("lidues"):
        draw(f"{name}_vine", vines)


def write_json(path, value):
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")


def remap(value, name):
    if isinstance(value, dict):
        return {k: remap(v, name) for k, v in value.items()}
    if isinstance(value, list):
        return [remap(v, name) for v in value]
    if isinstance(value, str):
        return value.replace("elven_oak", name).replace("alfheim_", "starland_")
    return value


def draw_assets(name):
    for folder in ("blockstates", "models/block", "models/item", "recipes"):
        for template in (ROOT / folder).glob("elven_oak_*.json"):
            value = json.loads(template.read_text(encoding="utf-8"))
            write_json(template.with_name(template.name.replace("elven_oak", name)), remap(value, name))
    sapling = f"{name}_sapling"
    sapling_model = f"gct_additions:{sapling}"
    sapling_texture = f"gct_additions:blocks/{sapling}"
    write_json(ROOT / "blockstates" / f"{sapling}.json", {"variants": {
        f"stage={stage},type=oak": {"model": sapling_model} for stage in (0, 1)
    }})
    write_json(ROOT / "models/block" / f"{sapling}.json", {
        "parent": "minecraft:block/cross", "textures": {"cross": sapling_texture}
    })
    write_json(ROOT / "models/item" / f"{sapling}.json", {
        "parent": "minecraft:item/generated", "textures": {"layer0": sapling_texture}
    })
    if name.endswith("lidues"):
        vine = f"{name}_vine"
        vine_texture = f"gct_additions:blocks/{vine}"
        state = json.loads((MINECRAFT / "blockstates/vine.json").read_text(encoding="utf-8"))
        for variant in state["variants"].values():
            template_name = variant["model"]
            model = json.loads((MINECRAFT / "models/block" / f"{template_name}.json").read_text(encoding="utf-8"))
            model["textures"] = {"particle": vine_texture, "vine": vine_texture}
            for element in model["elements"]:
                for face in element["faces"].values():
                    face.pop("tintindex", None)
            variant["model"] = f"gct_additions:{name}_{template_name}"
            write_json(ROOT / "models/block" / f"{name}_{template_name}.json", model)
        write_json(ROOT / "blockstates" / f"{vine}.json", state)
        write_json(ROOT / "models/item" / f"{vine}.json", {
            "parent": "minecraft:item/generated", "textures": {"layer0": vine_texture}
        })


if __name__ == "__main__":
    for species, palette in SPECIES.items():
        draw_wood(species, *palette)
        draw_assets(species)
