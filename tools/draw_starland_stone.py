from pathlib import Path
import json
import random

from PIL import Image


ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/gct_additions"


def stone_texture(seed, palette, seams, pores):
    rng = random.Random(seed)
    image = Image.new("RGB", (16, 16))
    clusters = [[rng.choice((-1, 0, 0, 0, 1)) for _ in range(8)] for _ in range(8)]
    for y in range(16):
        for x in range(16):
            speckle = rng.choice((-1, 0, 0, 0, 0, 1))
            shade = min(4, max(0, 2 + clusters[y // 2][x // 2] + speckle))
            image.putpixel((x, y), palette[shade])

    for start_x, start_y, length in seams:
        y = start_y
        for step in range(length):
            x = (start_x + step) % 16
            if step > 0:
                y = (y + rng.choice((0, 0, 0, 1, 1))) % 16
            image.putpixel((x, y), palette[0 if step % 3 else 1])
            image.putpixel((x, (y + 1) % 16), palette[3 if step % 3 else 4])

    for x, y, wide in pores:
        image.putpixel((x, y), palette[0])
        image.putpixel((x, (y + 1) % 16), palette[4])
        if wide:
            image.putpixel(((x + 1) % 16, y), palette[1])
            image.putpixel(((x + 1) % 16, (y + 1) % 16), palette[3])

    return image


def write_block(name, image):
    image.save(ASSETS / "textures/blocks" / f"{name}.png")
    block_model = f"gct_additions:{name}"
    files = {
        "blockstates": {"variants": {"normal": {"model": block_model}}},
        "models/block": {"parent": "block/cube_all", "textures": {"all": f"gct_additions:blocks/{name}"}},
        "models/item": {"parent": f"gct_additions:block/{name}"},
    }
    for directory, model in files.items():
        (ASSETS / directory / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n", encoding="ascii")


def main():
    write_block("moondew_bedrock", stone_texture(
        61432, [(61, 66, 90), (79, 89, 116), (100, 110, 135), (117, 127, 151), (140, 156, 176)],
        [(1, 2, 7), (8, 10, 7), (13, 14, 5)], [(10, 1, False), (4, 9, False), (12, 5, False)]))
    write_block("weathered_moondew_bedrock", stone_texture(
        78301, [(66, 67, 82), (91, 92, 105), (119, 120, 131), (143, 143, 153), (162, 169, 177)],
        [(0, 8, 8), (7, 1, 7), (11, 11, 8)],
        [(4, 4, True), (7, 12, True), (14, 4, False), (1, 13, False), (9, 7, False)]))
    write_block("porous_moondew_rock", stone_texture(
        66783, [(50, 57, 78), (68, 77, 98), (86, 94, 114), (100, 112, 133), (120, 134, 153)],
        [(4, 7, 6), (13, 14, 6)],
        [(1, 2, False), (6, 3, True), (11, 1, False), (13, 5, True), (2, 8, True), (10, 7, True),
         (5, 11, False), (13, 10, True), (0, 12, False), (8, 14, True)]))


if __name__ == "__main__":
    main()
