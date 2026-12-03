"""Pixel-paint the Nothic Mindwarp and build its rig/animations in live Blockbench."""

import argparse
import base64
import io
import json
from math import atan2, hypot, pi
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFont

from build_beholders import Beholder, editor_clip, png_data
from build_starland_mobs import Mcp, animation, rotations, write
from nothic_anatomy import EYE_PIVOT, TORSO_PIVOT, assemble_nothic


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/gct_additions"
PROJECT = ROOT / "tools/nothic_models/nothic_mindwarp.bbmodel"
PREVIEWS = ROOT / "build/nothic-previews"
NAME = "nothic_mindwarp"
PALETTES = {
    "hide": [(12, 17, 35), (22, 31, 55), (33, 48, 75), (48, 68, 97), (64, 90, 115)],
    "muscle": [(18, 22, 43), (30, 37, 63), (45, 55, 85), (60, 77, 106), (77, 95, 124)],
    "armor": [(10, 19, 35), (20, 36, 55), (31, 54, 75), (46, 77, 98), (66, 105, 122)],
    "horn": [(8, 12, 25), (17, 24, 41), (29, 40, 59), (43, 58, 77), (64, 79, 94)],
    "socket": [(7, 9, 24), (18, 21, 44), (34, 36, 65), (52, 56, 87), (69, 77, 108)],
    "mouth": [(4, 5, 13), (10, 10, 26), (18, 15, 35), (30, 23, 49), (44, 34, 65)],
    "fang": [(48, 64, 80), (85, 105, 118), (128, 153, 158), (177, 200, 196), (214, 232, 217)],
    "flame": [(15, 67, 152), (20, 110, 203), (40, 162, 236), (87, 213, 255), (193, 248, 255)],
    "scar": [(19, 43, 92), (25, 79, 150), (44, 135, 205), (88, 192, 242), (166, 236, 255)],
    "lid": [(11, 15, 31), (24, 30, 52), (37, 47, 73), (53, 66, 91), (68, 85, 110)],
}


class Mindwarp(Beholder):
    def __init__(self):
        super().__init__(NAME, False)

    def spike(self, parent, name, start, length, rotation, width=3):
        bone = self.bone(name, start, parent, rotation)
        x, y, z = start
        self.box(bone, (x - width / 2, y - 1, z - width / 2), (width, length, width), "horn")
        tip = max(1, width - 2)
        self.box(bone, (x - tip / 2, y + length - 1, z - tip / 2), (tip, 3, tip), "scar")

    def assemble(self):
        assemble_nothic(self)

    def paint_surface(self, skin, uv, size, style, seed, glow):
        u, v = uv
        w, h, d = size
        faces = ((d, 0, w, d, 1), (d + w, 0, w, d, -1), (0, d, d, h, -1),
                 (d, d, w, h, 0), (d + w, d, d, h, 0), (2 * d + w, d, w, h, -1))
        for face, (fx, fy, width, height, shade) in enumerate(faces):
            rng = Random(83117 + seed * 53 + face)
            vein = {}
            if style in ("armor", "hide", "muscle") and width > 3 and height > 4:
                path = width // 2 + (seed % 3 - 1)
                for y in range(1, height - 1):
                    if y % 3 == 0:
                        path = max(1, min(width - 2, path + rng.choice((-1, 1))))
                    if style == "armor" or (seed + face) % 4 == 0:
                        vein[(path, y)] = True
                        if y % 5 == 0 and path + 1 < width - 1:
                            vein[(path + 1, y)] = True
            for y in range(height):
                for x in range(width):
                    light = None
                    if style == "eye" and face == 3:
                        px, py = (2 * x + 1 - width) / width, (2 * y + 1 - height) / height
                        radius = hypot(px, py)
                        if radius > 0.98:
                            color = (12, 19, 38)
                        elif radius > 0.79:
                            color = (37, 76, 107) if y > height // 2 else (66, 112, 136)
                        elif hypot(px * 1.55, py * 1.25) < 0.57:
                            if abs(px) < 0.13 and abs(py) < 0.36:
                                color = (208, 242, 255)
                            else:
                                color = (117, 79, 235) if (x + y) % 2 else (145, 114, 251)
                            light = color
                        else:
                            stripe = int((atan2(py, px) + pi) * 11 / pi) % 3
                            color = ((25, 84, 145), (43, 123, 189), (59, 153, 210))[stripe]
                            light = color if radius < 0.65 and stripe == 2 else None
                        if (x, y) == (width // 2 - 1, height // 2 - 2):
                            color = light = (228, 253, 255)
                    else:
                        palette = PALETTES["socket" if style == "eye" else style]
                        tone = 2
                        if style in ("hide", "muscle"):
                            band = (y + (x + seed) // 3 + seed) % 5
                            tone = (2, 3, 2, 1, 2)[band]
                        if style in ("armor", "socket"):
                            band = (y + abs((x + seed) % 7 - 3)) % 5
                            tone = (3, 2, 2, 1, 1)[band]
                        if style in ("horn", "fang"):
                            tone = 3 if x < max(1, width // 2) else 1
                            if y == 0:
                                tone = min(4, tone + 1)
                        if style == "mouth":
                            tone = 0 if 0 < x < width - 1 else 1
                        if style == "lid":
                            tone = 3 if y == 0 else 1 + (x // 3 + y // 2) % 2
                        if style in ("scar", "flame"):
                            tone = 3 + ((x + y + seed) % 4 == 0)
                        if y == 0:
                            tone += 1
                        elif y == height - 1:
                            tone -= 1
                        tone = max(0, min(4, tone + shade))
                        base = palette[tone]
                        noise = rng.choice((-3, 0, 0, 0, 3))
                        color = tuple(max(0, min(255, c + noise)) for c in base)
                        if (x, y) in vein:
                            color = (47, 142, 202) if y % 4 else (98, 207, 247)
                            light = color
                        if style in ("scar", "flame"):
                            light = color
                    pixel = (u + fx + x, v + fy + y)
                    skin.putpixel(pixel, (*color, 255))
                    if light:
                        glow.putpixel(pixel, (*light, 255))

    def animations(self):
        idle = animation("idle", 3, True, {
            "torso": rotations((0, [0, 0, -1]), (1.5, [-3, 0, 1]), (3, [0, 0, -1])),
            "head": rotations((0, [2, -3, 0]), (1.5, [0, 3, 1]), (3, [2, -3, 0])),
            "left_arm": rotations((0, [2, 0, 1]), (1.5, [-2, 0, -1]), (3, [2, 0, 1])),
            "right_arm": rotations((0, [-2, 0, -1]), (1.5, [2, 0, 1]), (3, [-2, 0, -1])),
            "jaw": rotations((0, [0, 0, 0]), (1.5, [4, 0, 0]), (3, [0, 0, 0])),
        })
        walk = animation("walk", 1, True, {
            "body": ("position", [(0, [0, 0, 0]), (.25, [0, .6, 0]), (.5, [0, 0, 0]), (.75, [0, .6, 0]), (1, [0, 0, 0])]),
            "torso": rotations((0, [2, -5, -3]), (.5, [2, 5, 3]), (1, [2, -5, -3])),
            "head": rotations((0, [-2, 5, 2]), (.5, [-2, -5, -2]), (1, [-2, 5, 2])),
            "left_leg": rotations((0, [22, 0, 0]), (.5, [-22, 0, 0]), (1, [22, 0, 0])),
            "right_leg": rotations((0, [-22, 0, 0]), (.5, [22, 0, 0]), (1, [-22, 0, 0])),
            "left_shin": rotations((0, [-8, 0, 0]), (.25, [12, 0, 0]), (.5, [0, 0, 0]), (1, [-8, 0, 0])),
            "right_shin": rotations((0, [0, 0, 0]), (.5, [-8, 0, 0]), (.75, [12, 0, 0]), (1, [0, 0, 0])),
            "left_arm": rotations((0, [-16, 0, -2]), (.5, [18, 0, 3]), (1, [-16, 0, -2])),
            "right_arm": rotations((0, [18, 0, 2]), (.5, [-16, 0, -3]), (1, [18, 0, 2])),
            "left_forearm": rotations((0, [4, 0, 0]), (.5, [-7, 0, 0]), (1, [4, 0, 0])),
            "right_forearm": rotations((0, [-7, 0, 0]), (.5, [4, 0, 0]), (1, [-7, 0, 0])),
        })
        times = (0, .18, .65, 1.15, 1.2, 1.4, 1.53, 1.75, 2)
        def pose(bone, values):
            return bone, ("rotation", list(zip(times, values)))
        attack_tracks = dict((
            pose("torso", [[0,0,0],[5,0,0],[13,0,0],[18,0,0],[19,0,0],[-54,0,0],[-49,0,0],[-18,0,0],[0,0,0]]),
            pose("head", [[0,0,0],[-4,0,0],[-12,0,0],[-13,0,0],[-13,0,0],[25,0,0],[20,0,0],[9,0,0],[0,0,0]]),
            pose("left_arm", [[0,0,0],[35,0,-15],[145,-8,-28],[159,-9,-30],[162,-9,-30],[92,5,10],[87,5,8],[34,0,2],[0,0,0]]),
            pose("right_arm", [[0,0,0],[35,0,15],[145,8,28],[159,9,30],[162,9,30],[92,-5,-10],[87,-5,-8],[34,0,-2],[0,0,0]]),
            pose("left_forearm", [[0,0,0],[5,0,0],[17,0,0],[20,0,0],[20,0,0],[-25,0,0],[-23,0,0],[-4,0,0],[0,0,0]]),
            pose("right_forearm", [[0,0,0],[5,0,0],[17,0,0],[20,0,0],[20,0,0],[-25,0,0],[-23,0,0],[-4,0,0],[0,0,0]]),
            pose("left_hand", [[0,0,0],[8,0,0],[20,0,0],[24,0,0],[24,0,0],[-12,0,0],[-8,0,0],[0,0,0],[0,0,0]]),
            pose("right_hand", [[0,0,0],[8,0,0],[20,0,0],[24,0,0],[24,0,0],[-12,0,0],[-8,0,0],[0,0,0],[0,0,0]]),
            pose("left_leg", [[0,0,0],[-2,0,0],[-5,0,0],[-5,0,0],[-5,0,0],[12,0,-5],[10,0,-5],[4,0,-2],[0,0,0]]),
            pose("right_leg", [[0,0,0],[-2,0,0],[-5,0,0],[-5,0,0],[-5,0,0],[12,0,5],[10,0,5],[4,0,2],[0,0,0]]),
            pose("jaw", [[0,0,0],[5,0,0],[12,0,0],[16,0,0],[18,0,0],[24,0,0],[20,0,0],[5,0,0],[0,0,0]]),
        ))
        attack_tracks["body"] = ("position", [(0,[0,0,0]), (.65,[0,-.2,0]), (1.2,[0,-.25,0]),
                                                 (1.4,[0,0,0]), (1.53,[0,0,0]), (2,[0,0,0])])
        attack = animation("attack", 2, False, attack_tracks)
        for clip in (idle, attack):
            for lid in ("upper_lid", "lower_lid"):
                clip["bones"][lid] = [{"time": t, "scale": [1, 0, 1]} for t in (0, clip["animation_length"])]
        blink = animation("idle_blink", 5, True, {
            lid: ("scale", [(0,[1,0,1]), (3.30,[1,0,1]), (3.40,[1,1,1]),
                            (3.45,[1,1,1]), (3.58,[1,0,1]), (5,[1,0,1])])
            for lid in ("upper_lid", "lower_lid")
        })
        return [idle, walk, attack, blink]


def result(mcp, code):
    content = mcp.call("risky_eval", code=code)
    payload = next(x["text"] for x in content if x["type"] == "text")
    return json.loads(payload)


def build(editor=True):
    model = Mindwarp()
    model.assemble()
    skin, glow = model.textures()
    clips = model.animations()
    write(ASSETS / f"textures/entity/{NAME}.png", png_data(skin))
    write(ASSETS / f"textures/entity/{NAME}_glow.png", png_data(glow))
    write(ASSETS / f"models/entity/{NAME}.json", json.dumps({"bones": model.bones, "animations": clips}, separators=(",", ":")))
    if not editor:
        return model
    mcp = Mcp()
    mcp.call("create_project", name=NAME, format="bedrock")
    project_bones = []
    for bone in model.bones:
        item = bone.copy()
        if "rotation" in item:
            x, y, z = item["rotation"]
            item["rotation"] = [-x, y, -z]
        project_bones.append(item)
    geometry = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {
        "identifier": "geometry." + NAME, "texture_width": 256, "texture_height": 256,
        "visible_bounds_width": 5, "visible_bounds_height": 5, "visible_bounds_offset": [0, 2, 0]}, "bones": project_bones}]}
    skin_path = str(ASSETS / f"textures/entity/{NAME}.png")
    script = """(async () => {
      Undo.initEdit({elements:[],outliner:true,textures:[],animations:[]});
      const nativeBones = GEOMETRY["minecraft:geometry"][0].bones;
      const generatedProject = Project;
      const nativeGroups = new Map();
      for (const b of nativeBones) {
        const p=b.pivot,r=b.rotation||[0,0,0];
        const g=new Group({name:b.name,origin:[-p[0],p[1],p[2]],rotation:[-r[0],r[1],r[2]]});
        g.addTo(b.parent?nativeGroups.get(b.parent):null).init();nativeGroups.set(b.name,g);
        for (const c of b.cubes||[]) {
          const o=c.origin,s=c.size;
          new Cube({name:b.name,from:[-o[0]-s[0],o[1],o[2]],to:[-o[0],o[1]+s[1],o[2]+s[2]],origin:g.origin,box_uv:true,uv_offset:c.uv,autouv:0}).addTo(g).init();
        }
      }
      generatedProject.select();
      Project.texture_width=256; Project.texture_height=256;
      const tex = new Texture({name:'nothic_mindwarp',folder:'entity',namespace:'gct_additions'}).fromDataURL('data:image/png;base64,'+require('fs').readFileSync(SKIN).toString('base64')).add(false);
      Cube.all.forEach(c=>Object.values(c.faces).forEach(f=>f.texture=tex.uuid));
      const clips=CLIPS;
      for (const clip of clips) {
        const anim=new Animation({name:clip.name,length:clip.animation_length,loop:clip.loop?'loop':'once'}).add();
        for (const [name,frames] of Object.entries(clip.bones)) {
          const group=Group.all.find(g=>g.name===name);
          if (!group) throw Error('Missing rig bone '+name);
          const animator=anim.getBoneAnimator(group);
          for (const frame of frames) {
            const channel=['rotation','position','scale'].find(c=>frame[c]);
            const xyz=frame[channel];
            animator.addKeyframe({channel,time:frame.time,interpolation:'linear',data_points:[{x:xyz[0],y:xyz[1],z:xyz[2]}]});
          }
        }
      }
      Canvas.updateAll();
      Undo.finishEdit('Build Nothic Mindwarp model, texture and animations');
      return {bones:Group.all.length,cubes:Cube.all.length,animations:Animation.all.map(a=>a.name)};
    })()""".replace("GEOMETRY", json.dumps(geometry)).replace("SKIN", json.dumps(skin_path)).replace("CLIPS", json.dumps([editor_clip(clip) for clip in clips]))
    print(result(mcp, script))
    exported = result(mcp, "({content:Codecs.project.compile()})")
    write(PROJECT, exported["content"])
    result(mcp, "(() => {Project.save_path=" + json.dumps(str(PROJECT)) + ";Project.saved=true;return true;})()")
    print(f"Saved {PROJECT}; {len(model.bones)} bones, {len(model.boxes)} cubes, 4 animation clips")
    return model


def previews():
    mcp = Mcp()
    view_name = "nothic_export"
    mcp.call("create_offscreen_view", id=view_name, width=900, height=900, antialias=False)
    view = "Preview.all.find(p=>p.id==='mcp_offscreen_" + view_name + "')"

    def capture(clip, time, camera, size=900):
        code = """(() => {
          Animation.all.forEach(a=>a.playing=false);
          const a=Animation.all.find(a=>a.name===CLIP);a.select();a.playing=true;
          Timeline.setTime(TIME);Animator.preview();
          const v=VIEW;v.camera.position.set(...CAMERA);v.controls.target.set(0,18,0);
          v.camPers.fov=36;v.camPers.updateProjectionMatrix();
          return true;
        })()""".replace("CLIP", json.dumps(clip)).replace("TIME", str(time)).replace("VIEW", view).replace("CAMERA", json.dumps(camera))
        result(mcp, code)
        data = result(mcp, "new Promise(resolve=>Screencam.screenshotPreview(" + view + ",{width:" + str(size)
                      + ",height:" + str(size) + "},url=>resolve({image:url})))")
        return Image.open(io.BytesIO(base64.b64decode(data["image"].split(",")[1]))).convert("RGBA")

    try:
        poses = (("idle_front", "idle", 0, [51, 34, -83], "闲置 · 正面"),
                 ("idle_back", "idle", 0, [51, 34, 83], "闲置 · 背面"),
                 ("windup", "attack", 1.2, [51, 34, -83], "举臂蓄力"),
                 ("impact", "attack", 1.4, [51, 34, -83], "快速重砸"))
        contact = Image.new("RGB", (1200, 1260), (16, 22, 35))
        draw = ImageDraw.Draw(contact)
        font = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 24)
        for index, (name, clip, time, camera, label) in enumerate(poses):
            picture = capture(clip, time, camera)
            write(PREVIEWS / (name + ".png"), png_data(picture))
            tile = Image.new("RGBA", picture.size, (16, 22, 35, 255))
            tile.alpha_composite(picture)
            tile = tile.convert("RGB").resize((590, 590), Image.Resampling.NEAREST)
            x, y = (index % 2) * 600 + 5, (index // 2) * 630
            contact.paste(tile, (x, y))
            draw.text((x + 24, y + 590), label, font=font, fill=(154, 208, 235))
        contact.save(PREVIEWS / "nothic_mindwarp_preview.png")
        frames = []
        for frame in range(41):
            picture = capture("attack", min(2, frame / 20), [51, 34, -83], 600)
            canvas = Image.new("RGBA", picture.size, (16, 22, 35, 255))
            canvas.alpha_composite(picture)
            frames.append(canvas.convert("RGB"))
        frames[0].save(PREVIEWS / "nothic_mindwarp_slam.gif", save_all=True, append_images=frames[1:],
                       duration=50, loop=0, disposal=2)
        result(mcp, "(() => {Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name==='idle');a.select();a.playing=true;Timeline.setTime(0);Animator.preview();const v=Preview.selected;v.camera.position.set(51,33,-83);v.controls.target.set(0,18,0);v.camPers.fov=36;v.camPers.updateProjectionMatrix();Interface.getModeData().left_bar_width=250;Interface.getModeData().right_bar_width=260;resizeWindow();return true;})()")
        exported = result(mcp, "({content:Codecs.project.compile()})")
        write(PROJECT, exported["content"])
        result(mcp, "(() => {Project.saved=true;return true;})()")
    finally:
        try:
            mcp.call("delete_offscreen_view", view=view_name)
        except RuntimeError as failure:
            if "onContextMenu is not defined" not in str(failure):
                raise
            result(mcp, "(() => {const v=" + view + ";if(v){v.renderer.dispose();v.canvas.remove();Preview.all.remove(v);}return true;})()")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--assets-only", action="store_true")
    parser.add_argument("--previews-only", action="store_true")
    args = parser.parse_args()
    if args.previews_only:
        previews()
    else:
        build(not args.assets_only)
