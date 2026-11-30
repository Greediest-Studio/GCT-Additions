"""Draw Starland entity skins, and build their editable models via Blockbench MCP."""
import base64
import json
from pathlib import Path
import random
import struct
import urllib.request
import zlib

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
PROJECTS = ROOT / 'tools/starland_models'

# Bone name, pivot (Bedrock Y-up), cuboids (origin, size, surface color).
MOBS = {
    'starland_dragonfly': [
        ('body', (0, 2, 0), [((-2, 1, -3), (4, 3, 6), 'insect'), ((-1, 2, 3), (2, 2, 11), 'band')]),
        ('head', (0, 3, -4), [((-3, 1, -7), (6, 4, 4), 'insect'), ((-4, 2, -7), (2, 3, 3), 'wing'), ((2, 2, -7), (2, 3, 3), 'wing')]),
        ('left_wing', (2, 4, -1), [((2, 4, -4), (10, 1, 3), 'wing'), ((2, 4, 1), (8, 1, 3), 'wing')]),
        ('right_wing', (-2, 4, -1), [((-12, 4, -4), (10, 1, 3), 'wing'), ((-10, 4, 1), (8, 1, 3), 'wing')]),
    ],
    'starland_wanderer': [
        ('body', (0, 13, 0), [((-5, 12, -3), (10, 11, 6), 'cloth'), ((-5, 12, -4), (10, 2, 1), 'trim')]),
        ('head', (0, 23, 0), [((-4, 23, -4), (8, 8, 8), 'mask'), ((-5, 28, -3), (10, 4, 8), 'cloth')]),
        ('left_arm', (5, 22, 0), [((5, 9, -2), (3, 14, 4), 'cloth'), ((5, 8, -2), (3, 3, 4), 'insect')]),
        ('right_arm', (-5, 22, 0), [((-8, 9, -2), (3, 14, 4), 'cloth'), ((-8, 8, -2), (3, 3, 4), 'insect')]),
        ('left_leg', (3, 12, 0), [((1, 0, -2), (4, 12, 4), 'boot')]),
        ('right_leg', (-3, 12, 0), [((-5, 0, -2), (4, 12, 4), 'boot')]),
    ],
    'starland_guardian': [
        ('body', (0, 15, 0), [((-5, 10, -3), (10, 11, 6), 'armor'), ((-3, 14, -4), (6, 5, 2), 'crystal'), ((-3, 5, -2), (6, 5, 4), 'armor')]),
        ('head', (0, 21, 0), [((-4, 21, -4), (8, 7, 8), 'helm'), ((-1, 28, -1), (2, 2, 2), 'gold')]),
        ('left_arm', (5, 19, 0), [((5, 14, -3), (4, 7, 6), 'gold'), ((6, 8, -2), (3, 7, 4), 'armor')]),
        ('right_arm', (-5, 19, 0), [((-9, 14, -3), (4, 7, 6), 'gold'), ((-9, 8, -2), (3, 7, 4), 'armor')]),
        ('left_wing', (4, 18, 2), [((4, 17, 2), (8, 2, 4), 'crystal'), ((8, 15, 2), (5, 2, 3), 'wing')]),
        ('right_wing', (-4, 18, 2), [((-12, 17, 2), (8, 2, 4), 'crystal'), ((-13, 15, 2), (5, 2, 3), 'wing')]),
    ],
    'starland_wizard': [
        ('body', (0, 14, 0), [((-5, 12, -3), (10, 11, 6), 'robe'), ((-6, 1, -4), (12, 15, 8), 'robe'), ((-1, 3, -5), (2, 16, 1), 'trim')]),
        ('head', (0, 23, 0), [((-4, 23, -4), (8, 7, 8), 'wizard_mask'), ((-6, 28, -5), (12, 2, 10), 'robe'), ((-3, 30, -3), (6, 5, 6), 'robe'), ((0, 35, -2), (3, 3, 3), 'trim')]),
        ('left_arm', (5, 22, 0), [((5, 10, -2), (4, 13, 4), 'robe'), ((5, 8, -2), (4, 3, 4), 'wizard_mask')]),
        ('right_arm', (-5, 22, 0), [((-9, 10, -2), (4, 13, 4), 'robe'), ((-9, 8, -2), (4, 3, 4), 'wizard_mask'), ((-8, 3, -4), (2, 18, 2), 'boot'), ((-10, 20, -5), (5, 5, 4), 'crystal')]),
        ('left_leg', (3, 4, 0), [((1, 0, -3), (4, 4, 5), 'boot')]),
        ('right_leg', (-3, 4, 0), [((-5, 0, -3), (4, 4, 5), 'boot')]),
    ],
    'aeronous_golem': [
        ('body', (0, 19, 0), [((-9, 18, -5), (18, 17, 10), 'stone'), ((-4, 21, -6), (8, 9, 2), 'crystal')]),
        ('head', (0, 35, 0), [((-6, 35, -5), (12, 9, 10), 'golem_mask'), ((-7, 42, -4), (14, 3, 8), 'stone')]),
        ('left_arm', (9, 32, 0), [((9, 16, -4), (6, 18, 8), 'stone'), ((10, 11, -4), (5, 6, 8), 'armor')]),
        ('right_arm', (-9, 32, 0), [((-15, 16, -4), (6, 18, 8), 'stone'), ((-15, 11, -4), (5, 6, 8), 'armor')]),
        ('left_leg', (5, 18, 0), [((1, 0, -4), (7, 18, 8), 'stone')]),
        ('right_leg', (-5, 18, 0), [((-8, 0, -4), (7, 18, 8), 'stone')]),
    ],
}
COLORS = {
    'insect': (40, 104, 113), 'band': (63, 151, 144), 'wing': (136, 215, 201),
    'cloth': (45, 38, 64), 'trim': (136, 91, 130), 'mask': (79, 62, 90),
    'boot': (45, 45, 59), 'armor': (57, 76, 111), 'helm': (76, 95, 123),
    'gold': (179, 149, 86), 'crystal': (111, 182, 213), 'robe': (71, 49, 110),
    'wizard_mask': (91, 94, 124), 'stone': (96, 108, 133), 'golem_mask': (100, 116, 143),
}


def png(width, height, pixels):
    def chunk(tag, data):
        return struct.pack('>I', len(data)) + tag + data + struct.pack('>I', zlib.crc32(tag + data))

    rows = bytearray()
    for y in range(height):
        rows.append(0)
        for x in range(width):
            rows.extend(pixels.get((x, y), (0, 0, 0, 0)))
    return (b'\x89PNG\r\n\x1a\n'
            + chunk(b'IHDR', struct.pack('>IIBBBBB', width, height, 8, 6, 0, 0, 0))
            + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))


def model_and_texture(name, parts):
    width, height = 128, 128
    bones, pixels = [], {}
    x = y = row_height = 0
    rng = random.Random(name)
    for bone_name, pivot, entries in parts:
        cubes = []
        for origin, size, palette in entries:
            w, h, d = size
            span, rows = 2 * (w + d), h + d
            if x + span > width:
                x, y, row_height = 0, y + row_height, 0
            if y + rows > height:
                raise ValueError(f'{name} texture packing overflow')
            row_height = max(row_height, rows)
            cubes.append({'origin': origin, 'size': size, 'uv': [x, y]})
            base = COLORS[palette]
            faces = [(d, 0, w, d, 13), (d + w, 0, w, d, -11), (0, d, d, h, -10),
                     (d, d, w, h, 0), (d + w, d, d, h, -7), (2*d + w, d, w, h, -12)]
            for face, (fx, fy, fw, fh, shade) in enumerate(faces):
                mottles = {(i, j): rng.choice((-10, -4, 0, 0, 5, 9))
                           for i in range((fw + 1) // 2) for j in range((fh + 1) // 2)}
                for i in range(fw):
                    for j in range(fh):
                        light = shade + mottles[i//2, j//2] + rng.choice((-3, 0, 0, 3))
                        color = base
                        if i == 0 or i == fw - 1 or j == fh - 1:
                            light -= 12
                        if j == 0:
                            light += 9
                        if palette in {'armor', 'stone', 'helm'} and ((j + i//3) % 7 == 0):
                            light -= 9
                        if palette == 'crystal' and (i + j) % 5 == 0:
                            light += 35
                        if palette in {'mask', 'helm', 'wizard_mask', 'golem_mask'} and face == 3:
                            if j in {fh//2 - 1, fh//2} and (i in range(1, fw//3 + 1) or i in range(fw - fw//3 - 1, fw - 1)):
                                color, light = (181, 241, 251), 3
                        if palette == 'wing' and (i % 4 == 0 or j == 0):
                            light += 17
                        alpha = 220 if palette == 'wing' else 255
                        pixels[(x + fx + i, y + fy + j)] = tuple(max(0, min(255, c + light)) for c in color) + (alpha,)
            x += span
        bones.append({'name': bone_name, 'pivot': pivot, 'cubes': cubes})
    geometry = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.' + name, 'texture_width': width, 'texture_height': height,
                        'visible_bounds_width': 4, 'visible_bounds_height': 5, 'visible_bounds_offset': [0, 1.5, 0]},
        'bones': bones}]}
    return geometry, png(width, height, pixels)


def animation(name, duration, loop, tracks):
    return {'name': name, 'animation_length': duration, 'loop': loop,
            'bones': {bone: [{'time': time, channel: value} for time, value in frames]
                      for bone, (channel, frames) in tracks.items()}}


def rotations(*frames):
    return 'rotation', frames


def animations(name):
    if name == 'starland_dragonfly':
        return [animation('flight', .2, True, {
            'left_wing': rotations((0, [0, 0, -35]), (.1, [0, 0, 32]), (.2, [0, 0, -35])),
            'right_wing': rotations((0, [0, 0, 35]), (.1, [0, 0, -32]), (.2, [0, 0, 35])),
        })]
    if name == 'starland_guardian':
        moving = animation('flight', 1.15, True, {
            'body': ('position', [(0, [0, 0, 0]), (.55, [0, 2, 0]), (1.15, [0, 0, 0])]),
            'left_wing': rotations((0, [0, 0, -10]), (.55, [0, 0, 18]), (1.15, [0, 0, -10])),
            'right_wing': rotations((0, [0, 0, 10]), (.55, [0, 0, -18]), (1.15, [0, 0, 10])),
        })
    else:
        moving = animation('walk', 1.0, True, {
            bone: rotations((0, [swing, 0, 0]), (.5, [-swing, 0, 0]), (1.0, [swing, 0, 0]))
            for bone, swing in [('left_leg', 35), ('right_leg', -35), ('left_arm', -27), ('right_arm', 27)]
        })
    action = animation('cast' if name == 'starland_wizard' else 'attack', .3, False, {
        'right_arm': rotations((0, [0, 0, 0]), (.15, [-105, 0, 5]), (.3, [0, 0, 0])),
        'left_arm': rotations((0, [0, 0, 0]), (.15, [-55 if name == 'starland_wizard' else -26, 0, -5]), (.3, [0, 0, 0])),
    })
    return [moving, action]


class Mcp:
    def __init__(self):
        self.headers = {'Accept': 'application/json, text/event-stream', 'Content-Type': 'application/json'}
        response, headers = self.rpc('initialize', {
            'protocolVersion': '2025-03-26', 'capabilities': {}, 'clientInfo': {'name': 'Starland models', 'version': '1'}
        })
        self.headers.update({'Mcp-Session-Id': headers['Mcp-Session-Id'], 'Mcp-Protocol-Version': response['protocolVersion']})

    def rpc(self, method, params):
        request = urllib.request.Request('http://127.0.0.1:3000/bb-mcp',
            data=json.dumps({'jsonrpc': '2.0', 'id': 1, 'method': method, 'params': params}).encode(), headers=self.headers)
        with urllib.request.urlopen(request, timeout=30) as result:
            body = result.read().decode()
            if result.headers.get('content-type', '').startswith('text/event-stream'):
                body = next(line[6:] for line in body.splitlines() if line.startswith('data: '))
            data = json.loads(body)
            if 'error' in data:
                raise RuntimeError(data['error'])
            return data['result'], result.headers

    def call(self, tool, **arguments):
        result, _ = self.rpc('tools/call', {'name': tool, 'arguments': arguments})
        if result.get('isError'):
            raise RuntimeError(f'{tool}: {result["content"]}')
        return result['content']


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(content, (bytes, bytearray)):
        path.write_bytes(content)
    else:
        path.write_text(content + '\n', encoding='utf-8')


def loot_tables():
    loot = ASSETS / 'loot_tables/entities'

    def pool(name, entry):
        return {'name': name, 'rolls': 1, 'entries': [entry]}

    def item(name, low=1, high=1, meta=None, chance=None):
        functions = []
        if meta is not None:
            functions.append({'function': 'set_data', 'data': meta})
        if low != 1 or high != 1:
            functions.append({'function': 'set_count', 'count': {'min': low, 'max': high}})
        result = {'type': 'item', 'name': name, 'weight': 1}
        if functions:
            result['functions'] = functions
        if chance is not None:
            result['conditions'] = [{'condition': 'random_chance', 'chance': chance}]
        return result

    def save(name, pools):
        write(loot / (name + '.json'), json.dumps({'pools': pools}, indent=2))

    def optional(path, item_name, low=1, high=1, meta=None):
        save('optional/' + path, [pool('drop', item(item_name, low, high, meta))])
        return pool(path, {'type': 'loot_table', 'name': 'gct_additions:entities/optional/' + path, 'weight': 1,
                           'conditions': [{'condition': 'gct_additions:item_present', 'item': item_name}]})

    save('starland_dragonfly', [optional('dragonfly_wing', 'thebetweenlands:items_misc', meta=3)])
    save('starland_wanderer', [optional('stardust_wanderer', 'astralsorcery:itemcraftingcomponent', 4, 6, 2)])
    metals = [optional(metal, 'additions:' + metal + '_ingot', 0, 1) for metal in ('nasalum', 'lunarine')]
    dust = optional('stardust_elite', 'astralsorcery:itemcraftingcomponent', 4, 8, 2)
    for mob in ('starland_guardian', 'starland_wizard', 'aeronous_golem'):
        pools = [dust, *metals]
        if mob == 'aeronous_golem':
            pools.append(pool('aeronous_shard', item('gct_additions:aeronous_shard', chance=.075)))
        save(mob, pools)


def shard():
    shape = ['................', '.........h......', '........hbh.....', '.......hbbh.....',
             '......hbcbh.....', '.....hbcbbh.....', '....hbcbdh......', '...hbcbdh.......',
             '...hcbddh.......', '...hbdhdh.......', '....hddh........', '....hbh.........',
             '.....h..........', '................', '................', '................']
    colors = {'h': (54, 80, 119, 255), 'b': (99, 181, 208, 255),
              'c': (187, 235, 236, 255), 'd': (80, 130, 179, 255)}
    pixels = {(x, y): colors[c] for y, row in enumerate(shape) for x, c in enumerate(row) if c in colors}
    write(ASSETS / 'textures/items/aeronous_shard.png', png(16, 16, pixels))
    write(ASSETS / 'models/item/aeronous_shard.json', json.dumps({
        'parent': 'item/generated', 'textures': {'layer0': 'gct_additions:items/aeronous_shard'}}))


def main():
    loot_tables()
    shard()
    mcp = Mcp()
    for name, parts in MOBS.items():
        geometry, texture = model_and_texture(name, parts)
        write(ASSETS / f'textures/entity/{name}.png', texture)
        mcp.call('create_project', name=name, format='bedrock')
        mcp.call('from_geo_json', geojson=json.dumps(geometry))
        mcp.call('create_texture', name=name, width=128, height=128,
                 data='data:image/png;base64,' + base64.b64encode(texture).decode())
        motion = animations(name)
        for clip in motion:
            mcp.call('create_animation', **clip)
        project = mcp.call('export_model', codec_id='project', max_content_length=1000000)
        payload = json.loads(project[0]['text'])['content']
        write(PROJECTS / f'{name}.bbmodel', payload)
        # Compile the same animated cuboids into Minecraft's Java rendering coordinate system at runtime.
        write(ASSETS / f'starland/entity/{name}.json', json.dumps({
            'bones': geometry['minecraft:geometry'][0]['bones'], 'animations': motion}, separators=(',', ':')))
        print(f'{name}: Blockbench model and {len(motion)} animations')


if __name__ == '__main__':
    main()
