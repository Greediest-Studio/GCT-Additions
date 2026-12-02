"""Draw the 16x16 Warped Ruin block textures using Pillow."""

from pathlib import Path
import random

from PIL import Image, ImageDraw


ASSETS = Path(__file__).resolve().parents[1] / "src/main/resources/assets/gct_additions/textures/blocks"


def pick(colors, index):
    return colors[max(0, min(len(colors) - 1, index))]


def mottled(palette, seed):
    rng = random.Random(seed)
    cells = [(rng.randrange(16), rng.randrange(16), rng.randint(0, 4)) for _ in range(16)]
    tile = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            _, _, tone = min(cells, key=lambda c: min(abs(x - c[0]), 16 - abs(x - c[0]))
                             + min(abs(y - c[1]), 16 - abs(y - c[1])))
            tile.putpixel((x, y), pick(palette, tone + rng.choices((-1, 0, 1), (2, 7, 2))[0]))
    return tile


def bog_tiles():
    palette = ((44, 36, 32), (55, 45, 37), (66, 56, 40), (75, 65, 45), (87, 75, 48), (99, 89, 55))
    top = mottled(palette, 231)
    draw = ImageDraw.Draw(top)
    for x, y, run in ((2, 1, 3), (9, 4, 2), (13, 2, 2), (5, 6, 3), (1, 10, 3), (10, 9, 4),
                      (13, 13, 1), (5, 13, 3)):
        draw.line((x, y + 1, x + run, y + 1), fill=(46, 43, 31))
        draw.line((x + 1, y, x + run, y), fill=(103, 95, 53))
    draw.point(((3, 9), (4, 9), (1, 1), (7, 11), (13, 10), (0, 6), (15, 4)), fill=(117, 103, 61))
    side = mottled(((37, 29, 29), (46, 35, 31), (52, 41, 35), (62, 46, 37), (71, 51, 39), (84, 61, 43)), 393)
    for x, depth in enumerate((5, 5, 7, 6, 6, 5, 4, 4, 5, 7, 6, 6, 4, 3, 4, 5)):
        for y in range(depth):
            side.putpixel((x, y), top.getpixel((x, y + 3)))
    return top, side


def rift_shale():
    tile = mottled(((36, 38, 44), (44, 47, 54), (50, 54, 61), (58, 60, 66), (68, 67, 71), (77, 75, 79)), 8831)
    draw = ImageDraw.Draw(tile)
    seams = (((0, 4), (3, 3), (8, 3), (10, 4), (15, 4)), ((0, 10), (5, 10), (7, 8), (12, 8), (15, 10)),
             ((0, 14), (4, 14), (6, 13), (10, 13), (12, 14), (15, 14)))
    for seam in seams:
        draw.line(tuple((x, y + 1) for x, y in seam), fill=(83, 77, 82), width=1)
        draw.line(seam, fill=(28, 30, 36), width=1)
    draw.line(((8, 4), (6, 6), (6, 8)), fill=(34, 35, 42), width=1)
    draw.line(((12, 9), (10, 11), (11, 13)), fill=(41, 40, 47), width=1)
    return tile


def farstone():
    tile = mottled(((28, 24, 38), (38, 32, 49), (48, 40, 60), (56, 47, 72), (64, 53, 83), (72, 62, 95)), 880)
    draw = ImageDraw.Draw(tile)
    faults = (
        ((0, 5), (3, 4), (4, 7), (7, 7), (11, 4), (15, 5)),
        ((0, 12), (2, 11), (6, 12), (8, 15), (9, 0), (10, 1), (13, 1), (15, 2)),
    )
    for a, b in ((faults[0], None), (faults[1][:4], faults[1][4:])):
        for line in (a, b):
            if line:
                draw.line(line, fill=(29, 20, 38))
    draw.line(((3, 5), (4, 7), (6, 7)), fill=(104, 72, 118))
    draw.line(((9, 0), (10, 1), (13, 1)), fill=(90, 65, 109))
    draw.point(((9, 6), (1, 11), (6, 12), (14, 4)), fill=(132, 91, 134))
    return tile


def fungus():
    tile = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(tile)
    stems = (((4, 15), (5, 10), (5, 7)), ((8, 15), (8, 10), (10, 5)), ((10, 15), (12, 12), (12, 10)))
    for line in stems:
        draw.line(line, fill=(84, 57, 43, 255), width=2)
        draw.line(tuple((x - 1, y) for x, y in line), fill=(139, 101, 61, 255))
    draw.polygon(((1, 8), (2, 6), (4, 5), (6, 5), (8, 7), (8, 9), (2, 9)), fill=(74, 42, 34, 255))
    draw.polygon(((2, 8), (3, 6), (6, 6), (7, 8)), fill=(144, 88, 53, 255))
    draw.polygon(((6, 5), (7, 3), (9, 2), (12, 2), (14, 4), (14, 6), (7, 6)), fill=(81, 44, 36, 255))
    draw.polygon(((7, 5), (9, 3), (12, 3), (13, 4), (13, 5)), fill=(157, 92, 57, 255))
    draw.line(((8, 4), (11, 3)), fill=(194, 131, 81, 255))
    draw.polygon(((10, 10), (11, 8), (13, 7), (14, 8), (15, 10), (14, 11), (11, 11)), fill=(97, 53, 42, 255))
    draw.line(((11, 9), (13, 8), (14, 9)), fill=(177, 108, 69, 255))
    draw.point(((3, 7), (12, 4), (12, 9), (5, 7)), fill=(204, 147, 91, 255))
    return tile


def flesh_bloom():
    tile = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(tile)
    draw.line(((6, 15), (8, 11), (8, 8)), fill=(83, 41, 61, 255), width=3)
    draw.polygon(((5, 13), (3, 12), (1, 12), (2, 10), (5, 10), (6, 11), (8, 13)), fill=(96, 57, 73, 255))
    draw.polygon(((8, 12), (10, 9), (14, 8), (13, 11), (10, 13)), fill=(104, 59, 84, 255))
    draw.line(((3, 11), (5, 11)), fill=(143, 87, 104, 255))
    draw.line(((10, 11), (12, 10)), fill=(149, 96, 118, 255))
    draw.polygon(((8, 1), (11, 2), (12, 4), (11, 6), (10, 8), (7, 10), (5, 9), (4, 7), (4, 5), (6, 4), (6, 2)),
                 fill=(84, 34, 53, 255))
    draw.polygon(((8, 2), (10, 3), (11, 4), (10, 6), (8, 7), (7, 9), (5, 8), (5, 6), (7, 5), (7, 3)),
                 fill=(158, 65, 84, 255))
    draw.line(((8, 3), (9, 4), (8, 6), (7, 7)), fill=(221, 123, 118, 255))
    draw.point(((6, 7), (10, 4), (9, 7)), fill=(184, 94, 112, 255))
    return tile


def rift_vine():
    tile = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(tile)
    spine = ((7, 0), (7, 2), (8, 4), (7, 7), (8, 9), (7, 13), (7, 15))
    draw.line(spine, fill=(66, 50, 79, 255), width=2)
    draw.line(((7, 1), (8, 4), (7, 7), (8, 9), (7, 13)), fill=(127, 93, 129, 255))
    leaves = (((7, 3), (4, 2), (2, 3), (4, 5), (6, 5)), ((8, 5), (11, 3), (13, 4), (12, 6), (10, 7)),
              ((7, 8), (4, 8), (3, 9), (5, 11), (7, 10)), ((8, 11), (10, 9), (12, 10), (11, 12), (9, 13)),
              ((7, 13), (5, 12), (4, 13), (5, 15), (6, 15)))
    for idx, leaf in enumerate(leaves):
        draw.polygon(leaf, fill=(76, 67 + idx * 2, 96, 255), outline=(48, 44, 63, 255))
        draw.point((leaf[1], leaf[2]), fill=(136, 107, 140, 255))
    return tile


def main():
    bog, bog_side = bog_tiles()
    tiles = {
        "warped_bog_crust": bog,
        "warped_bog_crust_side": bog_side,
        "warped_rift_shale": rift_shale(),
        "warped_farstone": farstone(),
        "warped_bog_fungus": fungus(),
        "warped_flesh_bloom": flesh_bloom(),
        "warped_rift_vine": rift_vine(),
    }
    for name, texture in tiles.items():
        texture.save(ASSETS / f"{name}.png")


if __name__ == "__main__":
    main()
