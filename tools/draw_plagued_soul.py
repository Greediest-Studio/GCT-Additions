"""Repaint Warped Soul as a bluefire-infected soul, one pixel at a time.

Keep the source silhouette, shading bands and curling white highlight. An
authored blue palette and a small cyan fissure distinguish the plagued variant
without changing the shape of the original soul.
"""
from pathlib import Path
import json

from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
PREVIEWS = ROOT / 'build/plagued-soul-previews'

SOURCE = ASSETS / 'textures/items/warped_soul.png'

# Explicit source-to-target colors retain all fourteen original shading bands.
PALETTE = {
    (14, 93, 96): (15, 42, 78),
    (16, 106, 109): (18, 57, 101),
    (17, 119, 123): (20, 69, 122),
    (19, 135, 140): (23, 83, 144),
    (20, 136, 141): (24, 89, 155),
    (21, 141, 146): (25, 99, 170),
    (21, 145, 150): (29, 109, 183),
    (23, 151, 156): (31, 121, 197),
    (23, 161, 167): (39, 138, 211),
    (26, 168, 173): (49, 156, 224),
    (29, 178, 184): (69, 177, 237),
    (31, 185, 191): (91, 200, 246),
    (29, 188, 194): (123, 221, 251),
    (240, 249, 249): (226, 253, 255),
}

# The infection runs through the existing body; it adds no outline pixels.
FISSURE = {
    (8, 6): (139, 235, 253),
    (8, 7): (199, 250, 255),
    (7, 8): (127, 226, 249),
    (8, 8): (165, 242, 255),
    (8, 9): (113, 218, 248),
    (9, 10): (94, 200, 240),
    (9, 11): (67, 174, 225),
}


def draw():
    with Image.open(SOURCE) as image:
        source = image.convert('RGBA')
    assert source.size == (16, 16), 'Warped Soul must remain a 16x16 sprite'
    result = source.copy()
    for y in range(source.height):
        for x in range(source.width):
            red, green, blue, alpha = source.getpixel((x, y))
            if alpha:
                result.putpixel((x, y), (*PALETTE[(red, green, blue)], alpha))
    for position, color in FISSURE.items():
        alpha = source.getpixel(position)[3]
        assert alpha, 'The infection must stay inside the original silhouette'
        result.putpixel(position, (*color, alpha))
    assert result.getchannel('A').tobytes() == source.getchannel('A').tobytes()
    return result


def main():
    image = draw()
    texture = ASSETS / 'textures/items/plagued_soul.png'
    texture.parent.mkdir(parents=True, exist_ok=True)
    image.save(texture)

    model = ASSETS / 'models/item/plagued_soul.json'
    model.parent.mkdir(parents=True, exist_ok=True)
    model.write_text(json.dumps({
        'parent': 'item/generated',
        'textures': {'layer0': 'gct_additions:items/plagued_soul'},
    }, indent=2) + '\n', encoding='utf-8')

    PREVIEWS.mkdir(parents=True, exist_ok=True)
    preview = Image.new('RGBA', (320, 320), (26, 30, 38, 255))
    preview.alpha_composite(image.resize((256, 256), Image.Resampling.NEAREST), (32, 32))
    preview.save(PREVIEWS / 'plagued_soul.png')
    print('Repainted the original Warped Soul as a 16x16 bluefire-infected soul.')


if __name__ == '__main__':
    main()
