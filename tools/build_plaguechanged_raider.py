"""Paint a new raider skin pixel by pixel, then build and animate it in Blockbench MCP."""

import argparse
import base64
import io
import json
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFont

from build_beholders import Beholder, editor_clip, png_data
from build_nothic_mindwarp import result
from build_starland_mobs import Mcp, animation, rotations, write


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/gct_additions"
NAME = "plaguechanged_raider"
PROJECT = ROOT / f"tools/plaguechanged_models/{NAME}.bbmodel"
PREVIEWS = ROOT / "build/plaguechanged-previews"
PALETTES = {
    "skin": ((17, 32, 53), (25, 48, 75), (36, 67, 96), (53, 91, 119), (77, 117, 141)),
    "muscle": ((19, 37, 57), (29, 58, 83), (44, 82, 107), (63, 106, 129), (86, 133, 149)),
    "face": ((28, 45, 63), (45, 66, 84), (68, 91, 107), (92, 118, 129), (126, 150, 154)),
    "chitin": ((7, 16, 28), (15, 29, 43), (28, 46, 62), (43, 66, 82), (62, 90, 102)),
    "edge": ((24, 48, 68), (40, 77, 96), (66, 113, 129), (104, 155, 165), (165, 209, 206)),
    "cloth": ((13, 15, 28), (23, 24, 41), (35, 34, 53), (50, 47, 68), (66, 61, 84)),
    "rag": ((20, 20, 33), (32, 30, 46), (46, 42, 58), (60, 54, 70), (78, 70, 85)),
    "mouth": ((5, 9, 17), (10, 15, 26), (19, 23, 38), (35, 38, 53), (51, 56, 69)),
    "tooth": ((61, 83, 95), (100, 124, 129), (150, 173, 167), (193, 211, 194), (224, 236, 216)),
    "vein": ((10, 65, 134), (21, 106, 182), (41, 155, 220), (89, 207, 249), (179, 242, 255)),
}


class Raider(Beholder):
    def __init__(self):
        super().__init__(NAME, False)

    def assemble(self):
        body = self.bone("body", (0, 12, 0), None)
        self.box(body, (-3.5, 10, -2), (7, 4, 5), "cloth")
        self.box(body, (-4, 13, -2.25), (8, 1, 5), "rag")
        self.box(body, (-.5, 12, -2.6), (1, 2, 1), "chitin")
        torso = self.bone("torso", (0, 13, 0), "body", (-22, 0, 0))
        self.box(torso, (-3, 14, -2), (6, 5, 5), "skin")
        self.box(torso, (-4, 18, -2), (8, 5, 5), "skin")
        for side in (-1, 1):
            self.box(torso, (side * 2 - 1.5, 19, -3), (3, 3, 2), "muscle")
            self.box(torso, (side * 1.5 - 1, 15, -2.5), (2, 3, 1), "muscle")
        self.box(torso, (-.5, 16, -2.7), (1, 5, 1), "vein")
        self.box(torso, (-1, 15, 3), (2, 8, 1), "chitin")
        for y in (17, 20, 22):
            self.box(torso, (-1.5, y, 3), (3, 1, 2), "chitin")
        neck = self.bone("neck", (0, 23, 0), "torso")
        self.box(neck, (-1.5, 22, -1.5), (3, 2, 3), "skin")
        # Vanilla human head: a single 8x8x8 cube. All facial features,
        # including its blue eyes, live only in the pixel-painted skin.
        head = self.bone("head", (0, 21, 0), "torso", (16, 0, 0))
        self.box(head, (-4, 21, -4), (8, 8, 8), "human_head")
        for side, prefix in ((1, "left"), (-1, "right")):
            arm = self.bone(prefix + "_arm", (side * 4, 22, 0), "torso", (6, 0, side * 8))
            self.box(arm, (side * 4 - 1.5, 15, -2), (3, 8, 4), "muscle")
            self.box(arm, (side * 4 - 2, 20, -2.5), (4, 3, 5), "skin")
            forearm = self.bone(prefix + "_forearm", (side * 4, 15, 0), prefix + "_arm", (-12, 0, side * 4))
            self.box(forearm, (side * 4 - 1.5, 7, -1.5), (3, 8, 3), "skin")
            self.box(forearm, (side * 4 - 2, 7, -2.5), (4, 9, 5), "chitin")
            self.box(forearm, (side * 4 - 1.5, 10, -3), (3, 6, 2), "chitin")
            blade = self.bone(prefix + "_blade", (side * 5, 14, 0), prefix + "_forearm", (0, 0, -side * 8))
            self.box(blade, (side * 6 - 1, 4, -1.5), (2, 11, 4), "chitin")
            self.box(blade, (side * 6.5 - .5, 5, -2), (1, 9, 1), "edge")
            self.box(blade, (side * 6 - .5, 2, -1), (1, 3, 3), "edge")
            for index in range(4):
                y = 6 + index * 2
                thorn = self.bone(prefix + f"_serration_{index}", (side * 7, y, 0), prefix + "_blade",
                                  (0, 0, -side * (45 + index * 3)))
                self.box(thorn, (side * 7 - 1, y, -.5), (2, 3, 2), "chitin")
                self.box(thorn, (side * 7 - .5, y + 2, -.25), (1, 2, 1), "edge")
            hand = self.bone(prefix + "_hand", (side * 4, 7, -.5), prefix + "_forearm")
            self.box(hand, (side * 4 - 1.5, 5, -2), (3, 3, 3), "skin")
            for finger in range(2):
                self.box(hand, (side * 4 - 1.5 + finger * 2, 3.5, -2.5), (1, 2, 2), "edge")
            leg = self.bone(prefix + "_leg", (side * 1.75, 12, 0), "body", (-5, 0, side * 3))
            self.box(leg, (side * 1.75 - 1.5, 6, -1.5), (3, 6, 4), "cloth")
            self.box(leg, (side * 1.75 - 1.5, 10, -1.7), (3, 2, 1), "rag")
            self.box(leg, (side * 1.75 - 1.75, 5, -1.75), (4, 2, 4), "rag")
            shin = self.bone(prefix + "_shin", (side * 1.75, 6, 0), prefix + "_leg", (8, 0, 0))
            self.box(shin, (side * 1.75 - 1.5, 1, -1.5), (3, 5, 3), "skin")
            self.box(shin, (side * 1.75 - 1.5, 1, 1), (3, 3, 1), "chitin")
            foot = self.bone(prefix + "_foot", (side * 1.75, 1, 0), prefix + "_shin", (-3, 0, 0))
            self.box(foot, (side * 1.75 - 1.5, 0, -3.5), (3, 2, 5), "skin")
            self.box(foot, (side * 1.75 - 1.5, 0, -4.5), (3, 1, 2), "edge")

    def paint_surface(self, skin, uv, size, style, seed, glow):
        u, v = uv
        w, h, d = size
        faces = ((d, 0, w, d, 1), (d+w, 0, w, d, -1), (0, d, d, h, -1),
                 (d, d, w, h, 0), (d+w, d, d, h, -1), (2*d+w, d, w, h, -1))
        if style == "human_head":
            self.paint_human_head(skin, glow, (u, v), faces, seed)
            return
        for face, (fx, fy, width, height, shade) in enumerate(faces):
            rng = Random(24917 + seed * 101 + face * 17)
            vein_x = 1 if width <= 3 else rng.randrange(1, width - 1)
            for y in range(height):
                if y % 3 == 1:
                    vein_x = max(0, min(width - 1, vein_x + rng.choice((-1, 0, 1))))
                for x in range(width):
                    emit = False
                    tone = 2
                    if style in ("skin", "muscle", "face"):
                        tone = (2, 3, 2, 1, 2)[(y + (x + seed) // 3 + seed) % 5]
                    elif style == "chitin":
                        tone = (3, 2, 1, 1)[(y + abs(x-width//2)) % 4]
                    elif style == "edge":
                        tone = 3 if x <= width // 2 else 1
                    elif style in ("cloth", "rag"):
                        tone = 1 + ((x + seed) // 2 % 3)
                        if (x + y + seed) % 7 == 0:
                            tone = max(0, tone - 1)
                    elif style == "mouth":
                        tone = 0 if x not in (0, width-1) else 1
                    elif style == "tooth":
                        tone = 3
                    elif style == "vein":
                        tone, emit = 3, True
                    if y == 0: tone += 1
                    if y == height - 1: tone -= 1
                    color = PALETTES[style][max(0, min(4, tone + shade))]
                    noise = rng.choice((-2, 0, 0, 2))
                    color = tuple(max(0, min(255, c+noise)) for c in color)
                    if style in ("skin", "muscle", "chitin") and height >= 4 and width >= 2:
                        if x == vein_x and (seed + face) % 3 == 0 and y not in (0, height-1):
                            color = (32, 128, 198) if y % 3 else (75, 199, 247)
                            emit = True
                    if style == "face" and face == 3 and width == 6 and height == 5:
                        if y == 2 and x in (1, 4):
                            color, emit = (161, 233, 255), True
                        elif y == 4 and x in (1, 2, 3, 4):
                            color = (32, 43, 57)
                        elif x == 0 and y in (2, 3):
                            color = (43, 118, 169)
                    if style == "edge" and width == 1 and height > 3 and y % 3 == 0:
                        color, emit = (79, 187, 222), True
                    skin.putpixel((u+fx+x, v+fy+y), (*color, 255))
                    if emit: glow.putpixel((u+fx+x, v+fy+y), (*color, 255))

    @staticmethod
    def paint_human_head(skin, glow, uv, faces, seed):
        """Eight-pixel human face; four blue eye texels are the only glow."""
        u, v = uv
        flesh = ((30, 53, 67), (49, 75, 86), (70, 97, 103),
                 (92, 118, 121), (117, 141, 143))
        hair = ((11, 19, 28), (18, 29, 39), (26, 40, 48), (37, 53, 59))
        face_pixels = (
            "HHHHHHHH",
            "HHHHHHHH",
            "HbbssbbH",
            "#LbnnbR#",
            "s#ENnE#s",
            "scnmmncs",
            "scmTtmls",
            "sscnncns",
        )
        expression = {
            "H": hair[1], "b": (15, 31, 41), "s": flesh[2],
            "#": (27, 45, 58), "n": flesh[1], "N": flesh[3],
            "L": (145, 234, 255), "R": (126, 219, 255), "E": (39, 127, 200),
            "c": (43, 68, 80), "m": (7, 18, 28), "l": (36, 59, 71),
            "T": (177, 196, 186), "t": (136, 162, 160),
        }
        for face, (fx, fy, width, height, shade) in enumerate(faces):
            rng = Random(61173 + seed * 13 + face * 37)
            for y in range(height):
                for x in range(width):
                    tone = 2 + (y < 3) - (y > 5) + shade
                    color = flesh[max(0, min(4, tone))]
                    emit = False
                    if face == 0 or face == 5:
                        color = hair[(x // 2 + y // 3 + face) % len(hair)]
                    elif face in (2, 4):
                        # Short dark hair, sideburn and a flat painted ear.
                        back = x >= 5 if face == 2 else x <= 2
                        if y < 3 or back:
                            color = hair[(x // 2 + y // 2) % len(hair)]
                        elif y in (4, 5) and x in (3, 4):
                            color = flesh[1 if x == 3 else 3]
                    elif face == 3:
                        # Inward-pressed brows, sunken diagonal eyes and an
                        # uneven clenched mouth are painted on the vanilla cube.
                        feature = face_pixels[y][x]
                        color = expression[feature]
                        if feature == "H":
                            color = hair[(x // 2 + y) % len(hair)]
                        emit = feature in ("L", "R", "E")
                    noise = rng.choice((-2, 0, 0, 2))
                    color = tuple(max(0, min(255, c + noise)) for c in color)
                    point = (u + fx + x, v + fy + y)
                    skin.putpixel(point, (*color, 255))
                    if emit:
                        glow.putpixel(point, (*color, 255))

    def animations(self):
        idle = animation("idle", 3, True, {
            "torso": rotations((0,[-1,0,-1]), (1.5,[-4,0,1]), (3,[-1,0,-1])),
            "head": rotations((0,[1,-4,0]), (1.5,[3,4,0]), (3,[1,-4,0])),
            "left_arm": rotations((0,[0,0,1]), (1.5,[-2,0,-1]), (3,[0,0,1])),
            "right_arm": rotations((0,[-2,0,-1]), (1.5,[0,0,1]), (3,[-2,0,-1])),
        })
        walk = animation("walk", 1, True, {
            "body": ("position", [(0,[0,0,0]),(.25,[0,.35,0]),(.5,[0,0,0]),(.75,[0,.35,0]),(1,[0,0,0])]),
            "torso": rotations((0,[-3,-4,-2]),(.5,[-3,4,2]),(1,[-3,-4,-2])),
            "head": rotations((0,[2,4,1]),(.5,[2,-4,-1]),(1,[2,4,1])),
            "left_leg": rotations((0,[26,0,0]),(.5,[-26,0,0]),(1,[26,0,0])),
            "right_leg": rotations((0,[-26,0,0]),(.5,[26,0,0]),(1,[-26,0,0])),
            "left_shin": rotations((0,[0,0,0]),(.25,[16,0,0]),(.5,[0,0,0]),(1,[0,0,0])),
            "right_shin": rotations((0,[0,0,0]),(.5,[0,0,0]),(.75,[16,0,0]),(1,[0,0,0])),
            "left_arm": rotations((0,[-18,0,-2]),(.5,[16,0,2]),(1,[-18,0,-2])),
            "right_arm": rotations((0,[16,0,2]),(.5,[-18,0,-2]),(1,[16,0,2])),
            "left_forearm": rotations((0,[-5,0,0]),(.5,[5,0,0]),(1,[-5,0,0])),
            "right_forearm": rotations((0,[5,0,0]),(.5,[-5,0,0]),(1,[5,0,0])),
        })
        melee = animation("melee", .6, False, {
            "torso": rotations((0,[0,0,0]),(.16,[5,-16,-5]),(.30,[-12,20,8]),(.42,[-8,12,5]),(.6,[0,0,0])),
            "head": rotations((0,[0,0,0]),(.16,[-3,12,0]),(.30,[6,-15,0]),(.6,[0,0,0])),
            "right_arm": rotations((0,[0,0,0]),(.16,[105,-25,28]),(.30,[78,25,-34]),(.42,[40,12,-12]),(.6,[0,0,0])),
            "right_forearm": rotations((0,[0,0,0]),(.16,[12,-12,0]),(.30,[-16,8,0]),(.6,[0,0,0])),
            "left_arm": rotations((0,[0,0,0]),(.16,[40,0,-18]),(.30,[24,0,-10]),(.6,[0,0,0])),
        })
        dash = animation("dash", 2.5, False, {
            "body": ("position", [(0,[0,0,0]),(.3,[0,-.25,0]),(1.9,[0,-.25,0]),(2,[0,0,0]),(2.5,[0,0,0])]),
            "torso": rotations((0,[0,0,0]),(.45,[5,-9,-4]),(1.8,[8,-12,-6]),(1.95,[8,-12,-6]),
                               (2,[-26,18,8]),(2.12,[-20,12,5]),(2.5,[0,0,0])),
            "head": rotations((0,[0,0,0]),(.45,[-3,9,3]),(1.95,[-5,12,3]),(2,[15,-18,-4]),(2.5,[0,0,0])),
            "right_arm": rotations((0,[0,0,0]),(.45,[148,-12,25]),(1.8,[155,-15,28]),(1.95,[158,-15,28]),
                                   (2,[95,12,-24]),(2.12,[70,10,-18]),(2.5,[0,0,0])),
            "right_forearm": rotations((0,[0,0,0]),(.45,[15,-7,0]),(1.95,[18,-9,0]),(2,[-10,8,0]),(2.5,[0,0,0])),
            "left_arm": rotations((0,[0,0,0]),(.45,[80,6,-54]),(1.8,[83,8,-57]),(1.95,[85,8,-58]),
                                  (2,[85,-10,22]),(2.12,[55,-8,16]),(2.5,[0,0,0])),
            "left_forearm": rotations((0,[0,0,0]),(.45,[8,0,0]),(1.95,[10,0,0]),(2,[-12,0,0]),(2.5,[0,0,0])),
            "left_leg": rotations((0,[0,0,0]),(.45,[-7,0,3]),(1.95,[-7,0,3]),(2,[15,0,2]),(2.5,[0,0,0])),
            "right_leg": rotations((0,[0,0,0]),(.45,[7,0,-3]),(1.95,[7,0,-3]),(2,[-14,0,-2]),(2.5,[0,0,0])),
        })
        return [idle, walk, melee, dash]


def build(editor=True):
    model = Raider()
    model.assemble()
    skin, glow = model.textures()
    clips = model.animations()
    write(ASSETS / f"textures/entity/{NAME}.png", png_data(skin))
    write(ASSETS / f"textures/entity/{NAME}_glow.png", png_data(glow))
    write(ASSETS / f"models/entity/{NAME}.json", json.dumps({"bones":model.bones,"animations":clips}, separators=(",", ":")))
    if not editor: return
    mcp = Mcp()
    current = result(mcp, "({name:Project&&Project.name,cubes:Cube.all.length})")
    if current["name"] != NAME or current["cubes"]:
        mcp.call("create_project", name=NAME, format="bedrock")
    bones = []
    for bone in model.bones:
        item = bone.copy()
        if "rotation" in item:
            x, y, z = item["rotation"]
            item["rotation"] = [-x, y, -z]
        bones.append(item)
    geometry = {"format_version":"1.12.0","minecraft:geometry":[{"description":{
        "identifier":"geometry."+NAME,"texture_width":256,"texture_height":256,
        "visible_bounds_width":3,"visible_bounds_height":3,"visible_bounds_offset":[0,1.5,0]},"bones":bones}]}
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
      generatedProject.select();Project.texture_width=256;Project.texture_height=256;
      const t=new Texture({name:'plaguechanged_raider',folder:'entity',namespace:'gct_additions'}).fromDataURL('data:image/png;base64,'+require('fs').readFileSync(SKIN).toString('base64')).add(false);
      Cube.all.forEach(c=>Object.values(c.faces).forEach(f=>f.texture=t.uuid));
      for(const clip of CLIPS){
        const a=new Animation({name:clip.name,length:clip.animation_length,loop:clip.loop?'loop':'once'}).add();
        for(const [name,frames] of Object.entries(clip.bones)){
          const g=Group.all.find(g=>g.name===name);if(!g)throw Error('Missing raider bone '+name);
          const animator=a.getBoneAnimator(g);
          for(const frame of frames){const channel=['rotation','position','scale'].find(c=>frame[c]);const v=frame[channel];
            animator.addKeyframe({channel,time:frame.time,interpolation:'linear',data_points:[{x:v[0],y:v[1],z:v[2]}]});}
        }
      }
      Canvas.updateAll();Undo.finishEdit('Build Plaguechanged Raider and animations');
      Project.save_path=FILE;
      return {bones:Group.all.length,cubes:Cube.all.length,animations:Animation.all.map(a=>a.name)};
    })()""".replace("GEOMETRY",json.dumps(geometry)).replace("SKIN",json.dumps(str(ASSETS/f"textures/entity/{NAME}.png"))).replace("CLIPS",json.dumps([editor_clip(c) for c in clips])).replace("FILE",json.dumps(str(PROJECT)))
    print(result(mcp,script))
    write(PROJECT,result(mcp,"({content:Codecs.project.compile()})")["content"])
    result(mcp,"(() => {Project.saved=true;return true;})()")


def previews():
    mcp = Mcp()
    view_name = "raider_export"
    mcp.call("create_offscreen_view",id=view_name,width=900,height=900,antialias=False)
    view = "Preview.all.find(p=>p.id==='mcp_offscreen_"+view_name+"')"
    def capture(clip,time,camera,size=900):
        script = """(async () => {
          Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name===CLIP);a.select();a.playing=true;
          Timeline.setTime(TIME);Animator.preview();const v=VIEW;v.camera.position.set(...CAMERA);v.controls.target.set(0,17,0);
          v.camPers.fov=33;v.camPers.updateProjectionMatrix();return true;
        })()""".replace("CLIP",json.dumps(clip)).replace("TIME",str(time)).replace("VIEW",view).replace("CAMERA",json.dumps(camera))
        result(mcp,script)
        data=result(mcp,"new Promise(resolve=>Screencam.screenshotPreview("+view+",{width:"+str(size)+",height:"+str(size)+"},url=>resolve({image:url})))")
        return Image.open(io.BytesIO(base64.b64decode(data["image"].split(",")[1]))).convert("RGBA")
    try:
        contact=Image.new("RGB",(1200,1260),(16,22,35));draw=ImageDraw.Draw(contact)
        font=ImageFont.truetype("C:/Windows/Fonts/msyh.ttc",24)
        poses=(("front","idle",0,[46,31,-79],"佝偻站姿 · 正面"),("back","idle",0,[46,31,79],"闲置 · 背面"),
               ("charge","dash",1.8,[46,31,-79],"突进蓄力 · 锁定落点"),("strike","dash",2,[46,31,-79],"瞬身斩击"))
        for i,(name,clip,time,camera,label) in enumerate(poses):
            picture=capture(clip,time,camera);write(PREVIEWS/(name+".png"),png_data(picture))
            tile=Image.new("RGBA",picture.size,(16,22,35,255));tile.alpha_composite(picture)
            tile=tile.convert("RGB").resize((590,590),Image.Resampling.NEAREST)
            x,y=i%2*600+5,i//2*630;contact.paste(tile,(x,y));draw.text((x+24,y+590),label,font=font,fill=(154,208,235))
        contact.save(PREVIEWS/f"{NAME}_preview.png")
        frames=[]
        for i in range(51):
            picture=capture("dash",i/20,[46,31,-79],600)
            tile=Image.new("RGBA",picture.size,(16,22,35,255));tile.alpha_composite(picture);frames.append(tile.convert("RGB"))
        frames[0].save(PREVIEWS/f"{NAME}_dash.gif",save_all=True,append_images=frames[1:],duration=50,loop=0,disposal=2)
        result(mcp,"(() => {Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name==='idle');a.select();a.playing=true;Timeline.setTime(0);Animator.preview();const v=Preview.selected;v.camera.position.set(46,30,-79);v.controls.target.set(0,15,0);v.camPers.fov=33;v.camPers.updateProjectionMatrix();Interface.getModeData().left_bar_width=250;Interface.getModeData().right_bar_width=260;resizeWindow();return true;})()")
        write(PROJECT,result(mcp,"({content:Codecs.project.compile()})")["content"])
        result(mcp,"(() => {Project.saved=true;return true;})()")
    finally:
        try: mcp.call("delete_offscreen_view",view=view_name)
        except RuntimeError as failure:
            if "onContextMenu is not defined" not in str(failure): raise
            result(mcp,"(() => {const v="+view+";if(v){v.renderer.dispose();v.canvas.remove();Preview.all.remove(v);}return true;})()")


if __name__ == "__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--assets-only",action="store_true")
    parser.add_argument("--previews-only",action="store_true")
    args=parser.parse_args()
    if args.previews_only: previews()
    else: build(not args.assets_only)
