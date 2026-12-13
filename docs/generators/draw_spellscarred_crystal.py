"""Paint an original 16px Minecraft-style crystal, including its blue spellscar.

Run with Python and Pillow. The texture is drawn at its native pixel resolution;
it does not reuse another item's artwork or use smoothing/resampling.
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "src/main/resources/assets/gct_additions/textures/items/spellscarred_crystal.png"


def draw_crystal():
    image = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(image)
    outline = "#192b48"
    # Separate silhouettes are designed directly on the native 16px grid.
    d.polygon([(2, 6), (5, 8), (6, 12), (4, 14), (2, 12), (1, 8)], fill=outline)
    d.polygon([(2, 7), (4, 9), (4, 12), (3, 11), (2, 8)], fill="#79b2c7")
    d.line([(4, 9), (5, 12), (4, 13)], fill="#375e83")
    d.point((2, 8), fill="#b5e1e4")
    d.polygon([(14, 5), (15, 8), (13, 13), (10, 14), (10, 11), (12, 8)], fill=outline)
    d.polygon([(14, 6), (14, 8), (12, 12), (11, 12), (13, 8)], fill="#76b9cf")
    d.line([(14, 9), (13, 12), (11, 13)], fill="#375e83")
    d.point((14, 7), fill="#d6efeb")
    # Broad light and shadow facets remain legible at inventory scale.
    d.polygon([(9, 0), (12, 3), (13, 8), (11, 13), (8, 15), (5, 13), (5, 9), (7, 4)], fill=outline)
    d.polygon([(9, 1), (9, 6), (6, 11), (6, 9), (8, 4)], fill="#9ac6d0")
    d.polygon([(9, 1), (11, 3), (9, 6)], fill="#e2efeb")
    d.polygon([(9, 6), (11, 4), (12, 8), (10, 12), (8, 14), (7, 12)], fill="#4a82a8")
    d.line([(12, 6), (12, 8), (10, 12), (9, 13)], fill="#2d4c73")
    d.line([(8, 4), (7, 7), (6, 10)], fill="#c0e1df")
    d.line([(6, 12), (8, 14)], fill="#375e83")
    # Deliberate single-pixel bends form the blue spellscar across the prism.
    d.line([(7, 6), (9, 7), (8, 9), (10, 10), (9, 12)], fill="#7be1fa")
    d.point((7, 6), fill="#d7fffb")
    d.point((8, 9), fill="#d7fffb")
    d.point((10, 10), fill="#b5f7ff")
    d.point((6, 8), fill="#69d6ef")
    d.point((11, 9), fill="#69d6ef")
    d.point((10, 5), fill="#83b4ca")
    return image


if __name__ == "__main__":
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    draw_crystal().save(OUTPUT)
    print(OUTPUT.relative_to(ROOT))
