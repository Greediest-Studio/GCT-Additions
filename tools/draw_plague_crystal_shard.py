"""Paint the original 16-pixel plague crystal shard, one authored pixel at a time.

The mineral shell shares the parent crystal's muted green-gray coloring. A broken
sky-blue seam and a pale exposed facet distinguish this item from a plain gem.
No existing bitmap is loaded or reused to construct the sprite.
"""
from pathlib import Path
import json

from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
PREVIEWS = ROOT / 'build/plague-shard-previews'

PALETTE = {
    '.': (0, 0, 0, 0),
    'D': (19, 33, 39, 255),
    'S': (49, 72, 72, 255),
    'F': (100, 126, 112, 255),
    'H': (181, 204, 169, 255),
    'A': (24, 111, 166, 255),
    'C': (80, 206, 235, 255),
    'W': (207, 251, 255, 255),
}

SPRITE = (
    '................',
    '..........D.....',
    '.........DHD....',
    '........DFHD....',
    '.......DFHCD....',
    '......DSFCCDD...',
    '.....DSFAWCFD...',
    '.....DSACFSD....',
    '....DSFCFFSD....',
    '...DSFACHSD.....',
    '..DSFACFSD......',
    '..DSFACSSD......',
    '.DSSACSD........',
    '.DSSSSD.........',
    '..DDDD..........',
    '................',
)


def draw():
    assert len(SPRITE) == 16 and all(len(row) == 16 for row in SPRITE)
    image = Image.new('RGBA', (16, 16))
    for y, row in enumerate(SPRITE):
        for x, pixel in enumerate(row):
            image.putpixel((x, y), PALETTE[pixel])
    return image


def main():
    image = draw()
    texture = ASSETS / 'textures/items/plague_crystal_shard.png'
    texture.parent.mkdir(parents=True, exist_ok=True)
    image.save(texture)
    model = ASSETS / 'models/item/plague_crystal_shard.json'
    model.parent.mkdir(parents=True, exist_ok=True)
    model.write_text(json.dumps({
        'parent': 'item/generated',
        'textures': {'layer0': 'gct_additions:items/plague_crystal_shard'},
    }, indent=2) + '\n', encoding='utf-8')

    PREVIEWS.mkdir(parents=True, exist_ok=True)
    enlarged = image.resize((256, 256), Image.Resampling.NEAREST)
    preview = Image.new('RGBA', (320, 320), (24, 29, 38, 255))
    preview.alpha_composite(enlarged, (32, 32))
    preview.save(PREVIEWS / 'plague_crystal_shard.png')
    print('Painted an original 16x16 plague crystal shard and item model.')


if __name__ == '__main__':
    main()
