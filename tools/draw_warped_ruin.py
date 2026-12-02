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


def pixel_line(tile, points, color):
    """Rasterize connected one-pixel strokes without smoothing."""
    for (x0, y0), (x1, y1) in zip(points, points[1:]):
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        error = dx + dy
        while True:
            tile.putpixel((x0 % 16, y0 % 16), color)
            if x0 == x1 and y0 == y1:
                break
            double_error = error * 2
            if double_error >= dy:
                error += dy
                x0 += sx
            if double_error <= dx:
                error += dx
                y0 += sy


def masonry_tiles(prefix, warped):
    """Paint distinct cut stone, weathering, carvings and pillar ends."""
    palette = (((45, 36, 47), (55, 43, 54), (65, 50, 62), (76, 59, 71), (89, 70, 82), (104, 83, 94))
               if warped else ((43, 49, 58), (52, 58, 68), (65, 70, 80), (77, 82, 92), (91, 96, 104), (108, 111, 119)))
    grout = (27, 21, 31) if warped else (27, 32, 41)
    shadow = (42, 30, 43) if warped else (42, 47, 58)
    highlight = (118, 90, 108) if warped else (125, 129, 137)
    rng = random.Random(55217 if warped else 55319)
    brick = Image.new("RGB", (16, 16))
    course_height = 8 if warped else 4
    brick_tones = [[rng.randrange(2, 5) for _ in range(2)] for _ in range(16 // course_height)]
    for y in range(16):
        row, local_y = divmod(y, course_height)
        offset = (2 if row % 2 else 6) if warped else (4 if row % 2 else 0)
        for x in range(16):
            local_x = (x - offset) % 8
            tone = brick_tones[row][((x - offset) % 16) // 8]
            tone += rng.choices((-1, 0, 1), (2, 8, 2))[0]
            if local_y == course_height - 1 or local_x == 7:
                color = grout
            elif local_y == 0 or local_x == 0:
                color = pick(palette, tone + 1)
            elif local_y == course_height - 2 or local_x == 6:
                color = pick(palette, tone - 1)
            else:
                color = pick(palette, tone)
            brick.putpixel((x, y), color)
    if warped:
        pixel_line(brick, ((3, 4), (4, 4), (5, 5)), shadow)
        pixel_line(brick, ((11, 11), (12, 11), (13, 12)), highlight)
    else:
        for stroke in (((1, 2), (4, 2)), ((9, 6), (12, 6)), ((5, 10), (7, 10)), ((10, 14), (14, 14))):
            pixel_line(brick, stroke, pick(palette, 2))

    cracked = brick.copy()
    for stroke in (((3, 0), (3, 2), (5, 3), (4, 5), (6, 7)),
                   ((11, 8), (10, 10), (12, 12), (11, 14), (11, 15)),
                   ((0, 11), (2, 10), (4, 11)), ((10, 10), (8, 11), (8, 12))):
        pixel_line(cracked, tuple((x + 1, y) for x, y in stroke), pick(palette, 4))
        pixel_line(cracked, stroke, grout)

    mossy = brick.copy()
    moss_colors = (((43, 45, 37), (58, 61, 44), (74, 76, 50), (91, 91, 61))
                   if warped else ((38, 48, 47), (49, 65, 58), (63, 81, 65), (81, 96, 75)))
    patches = ((2, 2, 3), (12, 6, 3), (4, 11, 3), (11, 14, 2))
    for y in range(16):
        for x in range(16):
            distance = min(abs(x - cx) + abs(y - cy) - radius for cx, cy, radius in patches)
            if distance <= 0 and rng.randrange(5) > 0:
                mossy.putpixel((x, y), moss_colors[rng.randrange(4)])
    for stroke in (((1, 2), (2, 3), (2, 5), (3, 6)), ((12, 4), (11, 5), (12, 7), (10, 8)),
                   ((3, 10), (4, 11), (4, 13), (5, 14))):
        pixel_line(mossy, stroke, moss_colors[2])

    chiseled = mottled(palette, 55621 if warped else 55631)
    for inset in (0, 2, 4):
        pixel_line(chiseled, ((inset, inset), (15 - inset, inset), (15 - inset, 15 - inset),
                             (inset, 15 - inset), (inset, inset)), grout)
        if inset < 4:
            pixel_line(chiseled, ((inset + 1, 14 - inset), (inset + 1, inset + 1),
                                 (14 - inset, inset + 1)), highlight)
    rune = (((6, 6), (9, 6), (9, 9), (7, 9), (7, 8), (8, 8)) if warped else
            ((6, 6), (9, 6), (9, 9), (6, 9), (6, 8), (8, 8)))
    pixel_line(chiseled, rune, highlight)
    chiseled.putpixel((6, 10), grout)

    pillar_side = mottled(palette, 55781 if warped else 55791)
    for x in range(16):
        for y in range(16):
            if x in (0, 3, 8, 11):
                pillar_side.putpixel((x, y), grout)
            elif x in (1, 4, 9, 12):
                pillar_side.putpixel((x, y), highlight if y % 4 else pick(palette, 4))
            elif x in (2, 7, 10, 15):
                pillar_side.putpixel((x, y), shadow)
            if y in (0, 15):
                pillar_side.putpixel((x, y), pick(palette, 3 if y == 0 else 1))

    pillar_top = mottled(palette, 55811 if warped else 55831)
    for inset in (0, 3, 6):
        pixel_line(pillar_top, ((inset, inset), (15 - inset, inset), (15 - inset, 15 - inset),
                               (inset, 15 - inset), (inset, inset)), grout)
        if inset < 6:
            pixel_line(pillar_top, ((inset + 1, 14 - inset), (inset + 1, inset + 1),
                                   (14 - inset, inset + 1)), highlight)
    return {
        f"{prefix}_bricks": brick,
        f"cracked_{prefix}_bricks": cracked,
        f"mossy_{prefix}_bricks": mossy,
        f"chiseled_{prefix}_bricks": chiseled,
        f"{prefix}_brick_pillar_side": pillar_side,
        f"{prefix}_brick_pillar_top": pillar_top,
    }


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
    tiles.update(masonry_tiles("warped_stone", True))
    tiles.update(masonry_tiles("rift_shale", False))
    for name, texture in tiles.items():
        texture.save(ASSETS / f"{name}.png")


if __name__ == "__main__":
    main()
