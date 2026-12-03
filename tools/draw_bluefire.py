"""Draw bright, looping Minecraft blue-fire sprites one pixel at a time.

Both the temporary summoned flame and the permanent plague flame share these
sprites. Layer 1 uses a different arrangement for vanilla-style body fire.
"""

from pathlib import Path
import json
import math

from PIL import Image


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/gct_additions"
BLOCKS = ASSETS / "textures/blocks"
FRAMES = 32
PALETTE = (
    (20, 74, 218, 255),
    (26, 113, 246, 255),
    (35, 161, 255, 255),
    (66, 204, 255, 255),
    (112, 230, 255, 255),
    (171, 248, 255, 255),
    (227, 255, 255, 255),
)


def write_json(path, value):
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def pixel_noise(x, y, seed):
    value = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    value = ((value ^ (value >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((value ^ (value >> 16)) & 255) / 255.0


def sprite(layer):
    sheet = Image.new("RGBA", (16, 16 * FRAMES))
    for frame in range(FRAMES):
        phase = frame * math.tau / FRAMES
        for y in range(16):
            height = 15.5 - y
            for x in range(16):
                best = -1.0
                for tongue in range(5):
                    offset = tongue * 1.638 + layer * 1.19
                    reach = 9.2 + 3.4 * math.sin(phase + offset) + (tongue % 2) * 1.6
                    if height > reach:
                        continue
                    taper = max(0.0, 1.0 - height / reach)
                    center = tongue * 3.4 + 0.5 + layer * 0.42
                    center += math.sin(phase + offset + height * 0.34) * (0.15 + height * 0.11)
                    width = 0.30 + taper * 2.45
                    tooth = (pixel_noise(x, y, tongue + layer * 11) - 0.5) * 0.50
                    gap = abs(x + 0.5 - center) / width + tooth
                    if gap < 1.0:
                        best = max(best, (1.0 - gap) * 0.73 + taper * 0.32)
                if best < 0.0:
                    continue
                # Tiny blue cavities make individual flame tongues readable.
                dark = math.sin(phase * 2.0 + height * 0.83 + x * 1.15 + layer)
                if y < 11 and dark > 0.95 and best < 0.24:
                    continue
                jitter = (pixel_noise(x, y, layer + 81) - 0.5) * 0.45
                tone = max(0, min(len(PALETTE) - 1, int(best * 6.4 + jitter)))
                sheet.putpixel((x, y + frame * 16), PALETTE[tone])
        # A rising ember is intermittent; its animation also loops seamlessly.
        ember_y = 6 - frame % 8
        if frame % 8 < 6 and ember_y >= 0:
            ember_x = (3 + frame // 8 * 4 + layer * 3) % 16
            if sheet.getpixel((ember_x, ember_y + frame * 16))[3] == 0:
                sheet.putpixel((ember_x, ember_y + frame * 16), (103, 219, 255, 255))
    return sheet


def main():
    BLOCKS.mkdir(parents=True, exist_ok=True)
    sprites = []
    for layer, name in enumerate(("blue_fire", "blue_fire_layer_1")):
        tile = sprite(layer)
        tile.save(BLOCKS / (name + ".png"))
        write_json(BLOCKS / (name + ".png.mcmeta"), {"animation": {"frametime": 2, "interpolate": False}})
        sprites.append(tile)
    for name, texture in (("blue_fire", "blue_fire"), ("blue_fire_alt", "blue_fire_layer_1")):
        write_json(ASSETS / "models/block" / (name + ".json"), {
            "parent": "block/fire_floor", "textures": {
                "fire": "gct_additions:blocks/" + texture,
                "particle": "gct_additions:blocks/" + texture,
            },
        })
    variants = [
        {"model": "gct_additions:blue_fire"},
        {"model": "gct_additions:blue_fire_alt", "y": 90},
    ]
    write_json(ASSETS / "blockstates/blue_fire.json", {
        "variants": {"summoned=false": variants, "summoned=true": variants},
    })
    write_json(ASSETS / "blockstates/plague_blue_fire.json", {"variants": {"normal": variants}})
    write_json(ASSETS / "models/item/plague_blue_fire.json", {
        "parent": "item/generated", "textures": {"layer0": "gct_additions:blocks/blue_fire"},
    })
    preview = Image.new("RGBA", (16 * 8, 16 * 2), (20, 25, 40, 255))
    for layer, tile in enumerate(sprites):
        for i in range(8):
            frame = i * 4
            preview.alpha_composite(tile.crop((0, frame * 16, 16, frame * 16 + 16)), (i * 16, layer * 16))
    preview = preview.resize((1024, 256), Image.Resampling.NEAREST)
    (ROOT / "build/tmp").mkdir(parents=True, exist_ok=True)
    preview.save(ROOT / "build/tmp/bluefire-preview.png")
    print("Drew two bright 32-frame fire sprites and shared fire-floor models.")


if __name__ == "__main__":
    main()
