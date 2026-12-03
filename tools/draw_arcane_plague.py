"""Generate original pixel textures and models for the localized spellplague.

Run with Python and Pillow. All images use a deterministic pixel grid; terrain
variants retain the substrate's forms while every pixel is recolored and the
spellscars are drawn anew. No generated files are sourced from another mod.
"""

from pathlib import Path
import json
import math
import random

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/gct_additions"
BLOCKS = ASSETS / "textures/blocks"
EFFECTS = ASSETS / "textures/effects"
MOD = "gct_additions:"


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def save(image, name, folder=BLOCKS):
    folder.mkdir(parents=True, exist_ok=True)
    image.save(folder / (name + ".png"))


def clamp(value):
    return max(0, min(255, int(value)))


def spellscar(source_name, target_name, seed, plant=False, tint=0):
    source = Image.open(BLOCKS / (source_name + ".png")).convert("RGBA")
    rng = random.Random(seed)
    tile = Image.new("RGBA", source.size)
    for y in range(source.height):
        for x in range(source.width):
            r, g, b, a = source.getpixel((x, y))
            if a:
                # Cold, darkened substrate retains its rock layers and mortar.
                tone = rng.choice((-2, -1, 0, 0, 1, 2))
                tile.putpixel((x, y), (clamp(r * .68 + 4 + tone),
                                      clamp(g * .72 + 9 + tint + tone),
                                      clamp(b * .83 + 19 + tone), a))
    # Broken, branching veins. The thin dark rim stops the light from washing
    # out the existing material at the scale of a Minecraft block.
    draw = ImageDraw.Draw(tile)
    if plant:
        candidates = [(x, y) for y in range(1, 15) for x in range(1, 15)
                      if tile.getpixel((x, y))[3] and tile.getpixel((x + 1, y))[3]]
        rng.shuffle(candidates)
        for i, (x, y) in enumerate(candidates[:18]):
            color = ((33, 86, 140, 255), (62, 147, 193, 255), (123, 220, 233, 255))[i % 3]
            tile.putpixel((x, y), color)
        for x, y in candidates[:4]:
            if y > 1 and tile.getpixel((x, y - 1))[3]:
                tile.putpixel((x, y - 1), (176, 236, 241, 255))
    else:
        start = 3 + rng.randrange(8)
        line = [(start, 0)]
        for y in range(1, 16):
            x = max(1, min(14, line[-1][0] + rng.choice((-1, 0, 0, 1))))
            line.append((x, y))
        draw.line(line, fill=(16, 33, 57, 255), width=3)
        draw.line(line, fill=(42, 112, 171, 255), width=1)
        for i, (x, y) in enumerate(line):
            if i % 4 == 1:
                draw.point((x, y), fill=(113, 206, 230, 255))
        for origin, sign in ((5, -1), (10, 1)):
            x, y = line[origin]
            branch = [(x, y), (x + sign, y + 1), (x + sign * 2, y + 1),
                      (x + sign * 3, y + 2)]
            draw.line(branch, fill=(28, 79, 124, 255))
            draw.point(branch[-2], fill=(74, 160, 200, 255))
    save(tile, target_name)
    return tile


def ash():
    rng = random.Random(671205)
    tile = Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            n = rng.randrange(5)
            tile.putpixel((x, y), ((29, 35, 49), (36, 43, 59), (43, 51, 67),
                                  (50, 58, 73), (60, 64, 82))[n])
    for x, y in ((3, 5), (11, 2), (13, 11), (5, 13), (8, 8)):
        tile.putpixel((x, y), (49, 124, 180))
        tile.putpixel(((x + 1) % 16, y), (90, 182, 218))
    save(tile, "arcane_ash")
    return tile


def bomb_texture(name, face, armed=False):
    rng = random.Random(2817 + face)
    tile = Image.new("RGB", (16, 16))
    draw = ImageDraw.Draw(tile)
    for y in range(16):
        for x in range(16):
            n = rng.randrange(5)
            tile.putpixel((x, y), ((26, 26, 35), (34, 33, 44), (40, 38, 49),
                                  (45, 42, 54), (49, 45, 58))[n])
    draw.rectangle((0, 0, 15, 15), outline=(16, 16, 23))
    draw.rectangle((1, 1, 14, 14), outline=(87, 78, 95))
    if face == 0:
        for x in (2, 12):
            draw.rectangle((x, 0, x + 1, 15), fill=(75, 65, 84))
            draw.line((x, 1, x, 14), fill=(111, 96, 117))
        draw.rectangle((4, 4, 11, 11), fill=(17, 33, 53), outline=(93, 71, 115))
        draw.line(((5, 8), (7, 6), (9, 6), (10, 8), (8, 10), (6, 10), (5, 8)), fill=(69, 111, 156))
        draw.point(((7, 7), (9, 9)), fill=(104, 199, 226))
        draw.line(((4, 13), (7, 13), (7, 12)), fill=(119, 80, 151))
        draw.line(((9, 2), (9, 3), (11, 3)), fill=(143, 102, 169))
    elif face == 1:
        for rect in ((3, 3, 12, 12), (5, 5, 10, 10)):
            draw.rectangle(rect, outline=(88, 65, 112))
        draw.line(((5, 7), (7, 5), (9, 5), (11, 7), (11, 9), (9, 11), (7, 11), (5, 9), (5, 7)),
                  fill=(61, 139, 182))
        draw.rectangle((6, 6, 9, 9), fill=(32, 88, 137))
        draw.rectangle((7, 7, 8, 8), fill=(116, 218, 237))
        for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
            draw.rectangle((x, y, x + 1, y + 1), fill=(160, 139, 147))
    else:
        draw.rectangle((3, 3, 12, 12), outline=(84, 72, 95))
        draw.rectangle((6, 6, 9, 9), fill=(22, 24, 33), outline=(115, 100, 119))
        draw.line(((3, 8), (5, 8)), fill=(114, 75, 145))
        draw.line(((10, 8), (12, 8)), fill=(114, 75, 145))
    save(tile, name)
    return tile


def bomb_core():
    frames = Image.new("RGB", (16, 16 * 8))
    dormant = Image.new("RGB", (16, 16))
    for frame in range(8):
        for y in range(16):
            for x in range(16):
                band = min(x, y, 15 - x, 15 - y)
                grain = ((x * 3 + y * 7) % 5) - 2
                brightness = .78 + .22 * math.sin(frame * math.tau / 8)
                palette = ((18, 50, 78), (24, 86, 127), (39, 126, 171),
                           (66, 169, 202), (115, 209, 226), (176, 238, 244))
                color = palette[min(5, band)]
                frames.putpixel((x, y + frame * 16), tuple(clamp(c * brightness + grain) for c in color))
                dormant.putpixel((x, y), tuple(clamp(c * .32 + grain) for c in color))
    save(dormant, "arcane_bomb_core")
    save(frames, "arcane_bomb_core_armed")
    write_json(BLOCKS / "arcane_bomb_core_armed.png.mcmeta", {"animation": {"frametime": 3}})


def lava_texture(name, width, seed):
    frames = 16
    image = Image.new("RGB", (width, width * frames))
    rng = random.Random(seed)
    cells = [(rng.random() * width, rng.random() * width) for _ in range(width // 2)]
    palette = ((12, 23, 73), (17, 43, 115), (21, 73, 157), (31, 113, 192),
               (48, 156, 218), (90, 202, 235), (159, 233, 245))
    for frame in range(frames):
        phase = frame * math.tau / frames
        for y in range(width):
            for x in range(width):
                sx = x + 1.8 * math.sin(y / width * math.tau + phase)
                sy = y + 1.8 * math.cos(x / width * math.tau + phase)
                distance = min(math.hypot(min(abs(sx - cx) % width, width - abs(sx - cx) % width),
                                          min(abs(sy - cy) % width, width - abs(sy - cy) % width)) for cx, cy in cells)
                wave = (math.sin((sx + sy) * .47 + phase) + math.cos(sx * .62 - phase)) * .35
                value = min(6, max(0, int(distance / (width / 16) + wave)))
                image.putpixel((x, y + frame * width), palette[value])
    save(image, name)
    write_json(BLOCKS / (name + ".png.mcmeta"), {"animation": {"frametime": 3, "interpolate": False}})


def effects():
    rng = random.Random(818190)
    inner = Image.new("RGBA", (64, 64))
    ripple = Image.new("RGBA", (64, 64))
    shock = Image.new("RGBA", (64, 64))
    for y in range(64):
        for x in range(64):
            wave = math.sin(x * math.tau / 16 + math.sin(y * math.tau / 32))
            weave = math.cos(y * math.tau / 16 + math.sin(x * math.tau / 32))
            n = (wave + weave + 2) / 4
            grain = rng.randrange(-7, 8)
            inner.putpixel((x, y), (clamp(18 + 56 * n + grain), clamp(44 + 133 * n + grain),
                                     clamp(102 + 137 * n + grain), 255))
            distance = math.hypot(x - 31.5, y - 31.5)
            oscillation = (math.sin(distance * .62) + 1) / 2
            ripple.putpixel((x, y), (127, 217, 248, clamp(oscillation ** 5 * 190)))
            shock.putpixel((x, y), (208, 248, 255, clamp((1 - abs(distance - 26) / 2.2) * 255)))
    for _ in range(32):
        x, y = rng.randrange(64), rng.randrange(64)
        inner.putpixel((x, y), (123, 215, 242, 255))
    glow = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            d = math.hypot((x - 15.5) / 15.5, (y - 15.5) / 15.5)
            glow.putpixel((x, y), (255, 255, 255, clamp((max(0, 1 - d) ** 2) * 255)))
    spark = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            alpha = clamp((1 - d / 7) * 255)
            if d < 3:
                color = (228, 252, 255, alpha)
            else:
                color = (82, 191, 237, alpha)
            spark.putpixel((x, y), color)
    for name, image in (("rift_inner", inner), ("arcane_ripple", ripple), ("rift_glow", glow),
                        ("arcane_spark", spark), ("shockwave", shock)):
        save(image, name, EFFECTS)


def model_assets():
    def cube(name):
        write_json(ASSETS / "blockstates" / (name + ".json"), {"variants": {"normal": {"model": MOD + name}}})
        write_json(ASSETS / "models/block" / (name + ".json"),
                   {"parent": "block/cube_all", "textures": {"all": MOD + "blocks/" + name}})
        item(name)

    def item(name, parent=None):
        write_json(ASSETS / "models/item" / (name + ".json"), {"parent": MOD + "block/" + (parent or name)})

    for name in ("plagued_warprack", "plagued_rift_shale", "plagued_farstone"):
        cube(name)
    cube("plagued_bog_crust")
    write_json(ASSETS / "models/block/plagued_bog_crust.json", {"parent": "block/cube_bottom_top", "textures": {
        "bottom": MOD + "blocks/plagued_warprack", "side": MOD + "blocks/plagued_bog_crust_side",
        "top": MOD + "blocks/plagued_bog_crust"}})
    for name in ("plagued_bog_fungus", "plagued_flesh_bloom", "plagued_rift_vine"):
        write_json(ASSETS / "blockstates" / (name + ".json"), {"variants": {"normal": {"model": MOD + name}}})
        write_json(ASSETS / "models/block" / (name + ".json"),
                   {"parent": "block/cross", "textures": {"cross": MOD + "blocks/" + name}})
        write_json(ASSETS / "models/item" / (name + ".json"),
                   {"parent": "item/generated", "textures": {"layer0": MOD + "blocks/" + name}})

    for prefix in ("warped_stone", "rift_shale"):
        # Retain every original geometric variant and its rotation table, with
        # all references pointed at this family's newly drawn spellscar texture.
        for directory in ("blockstates", "models/block", "models/item"):
            folder = ASSETS / directory
            candidates = [p for p in folder.glob("*.json") if prefix + "_brick" in p.stem and not p.stem.startswith("plagued_")
                          and not any(p.stem.startswith(s + "plagued_") for s in ("cracked_", "mossy_", "chiseled_"))]
            for source in candidates:
                target_name = source.stem.replace(prefix, "plagued_" + prefix)
                value = source.read_text(encoding="utf-8").replace(prefix, "plagued_" + prefix)
                write_json(folder / (target_name + ".json"), json.loads(value))

    faces = {face: {"texture": "#all", "uv": [0, 15, 16, 16]}
             for face in ("north", "south", "east", "west")}
    faces.update({"up": {"texture": "#all"}, "down": {"texture": "#all", "cullface": "down"}})
    write_json(ASSETS / "models/block/arcane_ash.json", {"textures": {
        "all": MOD + "blocks/arcane_ash", "particle": MOD + "blocks/arcane_ash"},
        "elements": [{"from": [0, 0, 0], "to": [16, 1, 16], "faces": faces}]})
    write_json(ASSETS / "blockstates/arcane_ash.json", {"variants": {"normal": {"model": MOD + "arcane_ash"}}})
    item("arcane_ash")

    write_json(ASSETS / "blockstates/blueflame_lava.json", {"forge_marker": 1, "defaults": {"model": "forge:fluid"},
        "variants": {"blueflame_lava": [{"custom": {"fluid": "blueflame_lava"}}]}})

    def element(start, end, texture):
        return {"from": start, "to": end, "faces": {face: {"texture": "#" + texture}
                for face in ("north", "south", "east", "west", "up", "down")}}

    body = element([1, 0, 1], [15, 9, 15], "side")
    body["faces"]["up"]["texture"] = "#top"
    body["faces"]["down"]["texture"] = "#bottom"
    elements = [body, element([0, 2, 0], [16, 4, 16], "side"), element([5, 5, 5], [11, 15, 11], "core")]
    for x, z in ((0, 0), (13, 0), (0, 13), (13, 13)):
        elements.append(element([x, 0, z], [x + 3, 16, z + 3], "side"))
    for start, end in (([3, 12, 3], [13, 14, 5]), ([3, 12, 11], [13, 14, 13]),
                       ([3, 12, 5], [5, 14, 11]), ([11, 12, 5], [13, 14, 11])):
        elements.append(element(start, end, "top"))
    for armed in (False, True):
        name = "arcane_bomb_armed" if armed else "arcane_bomb"
        write_json(ASSETS / "models/block" / (name + ".json"), {"parent": "block/block", "textures": {
            "particle": MOD + "blocks/arcane_bomb_side", "side": MOD + "blocks/arcane_bomb_side",
            "top": MOD + "blocks/arcane_bomb_top", "bottom": MOD + "blocks/arcane_bomb_bottom",
            "core": MOD + "blocks/arcane_bomb_core" + ("_armed" if armed else "")}, "elements": elements})
    write_json(ASSETS / "blockstates/arcane_bomb.json", {"variants": {"armed=false": {"model": MOD + "arcane_bomb"},
        "armed=true": {"model": MOD + "arcane_bomb_armed"}}})
    item("arcane_bomb")


def translations():
    names = {
        "arcane_bomb": ("奥术爆弹", "Arcane Bomb"),
        "plagued_warprack": ("疫变扭曲岩", "Plagued Warprack"),
        "plagued_bog_crust": ("疫变污泥壳", "Plagued Bog Crust"),
        "plagued_rift_shale": ("疫变裂谷页岩", "Plagued Rift Shale"),
        "plagued_farstone": ("疫变远境岩", "Plagued Far Realm Stone"),
        "plagued_bog_fungus": ("疫变污沼菌", "Plagued Bog Fungus"),
        "plagued_flesh_bloom": ("疫变肉质花", "Plagued Flesh Bloom"),
        "plagued_rift_vine": ("疫变裂谷垂藤", "Plagued Rift Vine"),
        "arcane_ash": ("奥术灰烬", "Arcane Ash"),
        "blueflame_lava": ("蓝焰熔岩", "Blueflame Lava"),
    }
    for stem, zh, en in (("warped_stone", "扭曲石砖", "Warped Stone Brick"),
                         ("rift_shale", "裂谷页岩砖", "Rift Shale Brick")):
        prefix = "plagued_" + stem
        names[prefix + "_bricks"] = ("疫变" + zh, "Plagued " + en + "s")
        for mod, zh_mod, en_mod in (("cracked", "裂纹", "Cracked"), ("mossy", "苔蚀", "Mossy"),
                                    ("chiseled", "雕纹", "Chiseled")):
            names[mod + "_" + prefix + "_bricks"] = (zh_mod + "疫变" + zh, en_mod + " Plagued " + en + "s")
        for suffix, zh_suffix, en_suffix in (("pillar", "柱", "Pillar"), ("stairs", "楼梯", "Stairs"),
                                             ("slab", "台阶", "Slab"), ("double_slab", "双层台阶", "Double Slab"),
                                             ("wall", "墙", "Wall")):
            names[prefix + "_brick_" + suffix] = ("疫变" + zh + zh_suffix, "Plagued " + en + " " + en_suffix)
    additions = [{}, {}]
    for name, labels in names.items():
        for index in range(2):
            additions[index]["tile." + name + ".name"] = labels[index]
    for biome, labels in {
        "spellscarred_wasteland": ("魔痕荒原", "Spellscarred Wasteland"),
        "plagued_lowlands": ("疫变污沼", "Plagued Lowlands"),
        "spellscarred_rift": ("魔痕裂谷", "Spellscarred Rift"),
        "plagued_incursion": ("远境疫变带", "Plagued Far Realm Incursion"),
    }.items():
        for index in range(2):
            additions[index]["biome.gct_additions." + biome + ".name"] = labels[index]
    common = {
        "fluid.blueflame_lava": ("蓝焰熔岩", "Blueflame Lava"),
        "entity.unstable_far_realm_rift.name": ("不稳定远境裂缝", "Unstable Far Realm Rift"),
        "message.gct_additions.arcane_bomb.creative_only": ("奥术爆弹目前只能由创造模式玩家启动。", "Only Creative mode players can activate the arcane bomb."),
        "message.gct_additions.arcane_bomb.armed": ("奥术核心开始过载……", "The arcane core begins to overload..."),
        "message.gct_additions.arcane_bomb.countdown": ("奥术过载：%s 秒", "Arcane overload: %s seconds"),
    }
    for key, labels in common.items():
        for index in range(2):
            additions[index][key] = labels[index]
    for index, locale in enumerate(("zh_cn", "en_us")):
        path = ASSETS / "lang" / (locale + ".lang")
        current = path.read_text(encoding="utf-8")
        lines = [line for line in current.splitlines() if line.split("=", 1)[0] not in additions[index]]
        lines.extend(key + "=" + value for key, value in additions[index].items())
        path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main():
    previews = []
    for old, new, seed in (("warprack", "plagued_warprack", 117), ("warped_bog_crust", "plagued_bog_crust", 281),
                           ("warped_bog_crust_side", "plagued_bog_crust_side", 283),
                           ("warped_rift_shale", "plagued_rift_shale", 391), ("warped_farstone", "plagued_farstone", 811)):
        previews.append(spellscar(old, new, seed))
    for index, old in enumerate(("warped_bog_fungus", "warped_flesh_bloom", "warped_rift_vine")):
        previews.append(spellscar(old, old.replace("warped_", "plagued_"), 611 + index, True))
    previews.append(ash())
    for index, prefix in enumerate(("warped_stone", "rift_shale")):
        for number, name in enumerate((prefix + "_bricks", "cracked_" + prefix + "_bricks", "mossy_" + prefix + "_bricks",
                                        "chiseled_" + prefix + "_bricks", prefix + "_brick_pillar_side", prefix + "_brick_pillar_top")):
            previews.append(spellscar(name, name.replace(prefix, "plagued_" + prefix), 7917 + number * 37 + index * 91))
    for face, name in enumerate(("arcane_bomb_side", "arcane_bomb_top", "arcane_bomb_bottom")):
        previews.append(bomb_texture(name, face))
    bomb_core()
    lava_texture("blueflame_lava_still", 16, 893)
    lava_texture("blueflame_lava_flow", 32, 992)
    effects()
    model_assets()
    translations()
    preview = Image.new("RGBA", (16 * 8, 16 * math.ceil(len(previews) / 8)), (24, 25, 33, 255))
    for i, tile in enumerate(previews):
        preview.alpha_composite(tile.convert("RGBA"), ((i % 8) * 16, (i // 8) * 16))
    folder = ROOT / "build/tmp"
    folder.mkdir(parents=True, exist_ok=True)
    preview.resize((preview.width * 5, preview.height * 5), Image.Resampling.NEAREST).save(folder / "arcane-plague-preview.png")
    print("Arcane plague textures, geometry variants, animation metadata and translations generated.")


if __name__ == "__main__":
    main()
