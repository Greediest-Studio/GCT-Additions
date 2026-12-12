"""Draw the original blue scroll and book icon, without borrowed textures.

Run from any directory with Python and Pillow. Every output pixel is painted at
native resolution; no antialiasing, resampling, downloaded artwork or fonts.
"""
from pathlib import Path
import math
import random
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "src/main/resources/assets/gct_additions/textures"


def scroll():
    rng = random.Random(1385)
    image = Image.new("RGBA", (320, 256))
    pixels = image.load()
    paper = [
        (148, 181, 193, 255), (153, 185, 196, 255),
        (159, 190, 200, 255), (165, 195, 204, 255),
        (171, 200, 207, 255), (176, 204, 210, 255),
    ]
    # Uneven hide edges, a quiet reading area, and faint age spots.
    for y in range(25, 232):
        inset = rng.choice((0, 0, 0, 1, 1, 2))
        for x in range(22 + inset, 298 - inset):
            distance = min(x - 22, 297 - x, y - 25, 231 - y)
            stain = math.sin(x * .029 + y * .043) + math.sin(y * .095 - x * .013)
            shade = 3 + (1 if distance > 16 else -1) + (1 if stain > .9 else 0)
            if rng.random() < .045:
                shade -= 1
            pixels[x, y] = paper[max(0, min(5, shade))]
    d = ImageDraw.Draw(image)
    # Worn blue leather binding down both edges; all ornaments stay out of the text.
    for left, right in ((24, 29), (290, 295)):
        d.rectangle((left, 28, right, 229), fill="#416979")
        d.line((left + 1, 31, left + 1, 225), fill="#7698a1")
    for x in (33, 286):
        d.line((x, 35, x, 224), fill="#859c9f")
        for y in range(44, 219, 22):
            d.line((x - 2, y, x, y - 2, x + 2, y, x, y + 2, x - 2, y), fill="#6c939e")
    # The headline and body are typeset by Minecraft, never baked into the image.
    d.line((54, 51, 266, 51), fill="#7c9d9f")
    d.line((69, 52, 251, 52), fill="#b8c9c8")
    d.line((39, 69, 281, 69), fill="#839e9f")
    for x in (43, 277):
        d.polygon([(x, 40), (x + 3, 43), (x, 46), (x - 3, 43)], fill="#6e8e95")
        d.point((x, 43), fill="#c7d9d8")
    # Spindles, gilt ferrules, and chipped ends give this a rolled-scroll silhouette.
    for top in (11, 230):
        d.rectangle((17, top + 3, 303, top + 17), fill="#263c48")
        d.rectangle((18, top + 4, 302, top + 14), fill="#5f665b")
        d.rectangle((20, top + 5, 300, top + 8), fill="#989075")
        d.line((20, top + 6, 300, top + 6), fill="#b6aa83")
        d.line((20, top + 13, 300, top + 13), fill="#454f4b")
        for x in (12, 296):
            d.rectangle((x, top + 1, x + 11, top + 18), fill="#253942")
            d.rectangle((x + 2, top + 2, x + 9, top + 16), fill="#8b8061")
            d.rectangle((x + 3, top + 3, x + 7, top + 6), fill="#c3b486")
            d.line((x + 3, top + 14, x + 9, top + 14), fill="#5f614e")
    # A pale label over the lower roller keeps navigation legible in dark ink.
    d.rectangle((52, 229, 268, 250), fill="#415d68")
    d.rectangle((54, 229, 266, 248), fill="#b0c8cb")
    d.line((55, 230, 265, 230), fill="#ccdcd8")
    d.line((55, 248, 265, 248), fill="#6d8e96")
    for x in (57, 262):
        d.point((x, 232), fill="#788e8b")
        d.point((x, 245), fill="#788e8b")
    return image


def book():
    image = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(image)
    # The slanted page block is edged one pixel at a time like the vanilla books.
    d.polygon([(4, 7), (23, 2), (28, 7), (28, 26), (10, 31), (4, 26)], fill="#192c42")
    d.polygon([(7, 8), (25, 4), (27, 7), (27, 25), (10, 29), (7, 26)], fill="#a7c5c9")
    for y in (23, 25, 27):
        d.line((10, y, 26, y - 4), fill="#638b9f")
    d.polygon([(5, 6), (22, 2), (26, 5), (26, 23), (9, 28), (5, 25)], fill="#243e63")
    d.polygon([(9, 7), (23, 4), (25, 5), (25, 22), (10, 26), (9, 25)], fill="#3b5f7d")
    d.line((6, 7, 6, 24, 9, 26), fill="#667e8d")
    d.line((10, 8, 23, 5), fill="#9b9676")
    d.line((23, 6, 23, 21, 11, 24), fill="#9b9676")
    d.line((10, 8, 10, 24), fill="#807e67")
    for x, y in ((10, 8), (22, 5), (11, 23), (22, 20)):
        d.rectangle((x, y, x + 1, y + 1), fill="#d0bd86")
    # A blue fire sigil on the cover, with a small white-blue heart.
    d.polygon([(13, 19), (12, 16), (14, 12), (15, 15), (17, 9), (19, 13), (19, 16), (21, 14), (21, 18), (19, 21), (15, 22)], fill="#1e3e69")
    d.polygon([(14, 18), (14, 15), (16, 16), (17, 12), (18, 16), (20, 16), (19, 19), (17, 21)], fill="#5dbae0")
    d.polygon([(16, 18), (17, 15), (18, 18), (18, 20), (16, 20)], fill="#d9f5f3")
    d.point((17, 9), fill="#8fe0eb")
    return image


if __name__ == "__main__":
    for path, picture in ((TEXTURES / "gui/spellplague_origins.png", scroll()),
                          (TEXTURES / "items/spellplague_origins.png", book())):
        path.parent.mkdir(parents=True, exist_ok=True)
        picture.save(path)
        print(path.relative_to(ROOT), picture.size)
