"""Paint a new Minecraft-style Plagued Soul sprite, one authored pixel at a time.

The cold cyan soul has a pale core, two sunken eye marks, a muted teal skin and
separate curling flame tips. No source bitmap is loaded or recolored.
"""
from pathlib import Path
import json

from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
PREVIEWS = ROOT / 'build/plagued-soul-previews'

PALETTE = {
    '.': (0, 0, 0, 0),
    'D': (19, 36, 46, 255),
    'S': (43, 71, 80, 255),
    'G': (83, 117, 119, 255),
    'A': (29, 105, 151, 255),
    'C': (42, 162, 207, 255),
    'L': (94, 215, 234, 255),
    'W': (203, 250, 251, 255),
}

SPRITE = (
    '................',
    '.........D......',
    '...D....DAD.....',
    '...DS..DACD.....',
    '....DS.DALD.....',
    '....DGDAWLD.....',
    '...DSACLWWCD....',
    '..DSACLWWWLCD...',
    '..DACWASWLACD...',
    '..DACWSWWCALD...',
    '...DACWLLACD....',
    '....DAACCGD.....',
    '.....DASGD......',
    '....DSDD........',
    '...DSD..........',
    '....DD..........',
)


def draw():
    assert len(SPRITE) == 16 and all(len(row) == 16 for row in SPRITE)
    result = Image.new('RGBA', (16, 16))
    for y, row in enumerate(SPRITE):
        for x, pixel in enumerate(row):
            result.putpixel((x, y), PALETTE[pixel])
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
    print('Painted original 16x16 Plagued Soul texture and generated item model.')


if __name__ == '__main__':
    main()
