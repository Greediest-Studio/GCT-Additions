"""Paint and rig the low-slung Plaguegazer through the running Blockbench MCP."""

import argparse
import base64
import io
import json
from math import atan2, cos, hypot, pi, radians, sin
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFont

from build_beholders import Beholder, editor_clip, png_data
from build_nothic_mindwarp import result
from build_starland_mobs import Mcp, animation, rotations, write
from nothic_anatomy import EYE_PIVOT, TORSO_PIVOT, assemble_nothic


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/gct_additions"
NAME = "nothic_plaguegazer"
PROJECT = ROOT / f"tools/plaguegazer_models/{NAME}.bbmodel"
PREVIEWS = ROOT / "build/plaguegazer-previews"
PALETTES = {
    "hide": ((12, 19, 34), (22, 34, 53), (34, 52, 74), (50, 72, 94), (73, 99, 115)),
    "muscle": ((16, 29, 45), (25, 43, 62), (38, 62, 82), (54, 83, 101), (78, 110, 121)),
    "carapace": ((8, 17, 30), (18, 31, 46), (32, 50, 64), (48, 72, 85), (68, 97, 107)),
    "socket": ((7, 12, 24), (15, 23, 39), (27, 38, 56), (44, 58, 77), (66, 86, 102)),
    "mouth": ((4, 7, 16), (9, 13, 27), (19, 24, 40), (32, 37, 57), (49, 57, 75)),
    "fang": ((46, 70, 85), (80, 107, 118), (125, 152, 152), (178, 200, 188), (217, 232, 207)),
    "horn": ((10, 18, 30), (23, 37, 51), (39, 56, 68), (60, 80, 87), (89, 112, 112)),
    "scar": ((15, 61, 125), (25, 101, 172), (48, 152, 211), (92, 205, 246), (176, 239, 255)),
    "lid": ((11, 20, 33), (23, 35, 52), (36, 52, 71), (52, 73, 91), (77, 101, 115)),
}


class Gazer(Beholder):
    def __init__(self):
        super().__init__(NAME, False)

    def thorn(self, parent, name, pivot, length, rotation, width=2):
        bone=self.bone(name,pivot,parent,rotation)
        x,y,z=pivot
        self.box(bone,(x-width/2,y,z-width/2),(width,length,width),"horn")
        self.box(bone,(x-.5,y+length-1,z-.5),(1,2,1),"scar")

    def assemble(self):
        assemble_nothic(self, armor="carapace")

    def paint_surface(self,skin,uv,size,style,seed,glow):
        u,v=uv;w,h,d=size
        faces=((d,0,w,d,1),(d+w,0,w,d,-1),(0,d,d,h,-1),(d,d,w,h,0),
               (d+w,d,d,h,0),(2*d+w,d,w,h,-1))
        for face,(fx,fy,width,height,shade) in enumerate(faces):
            rng=Random(90713+seed*47+face*19)
            vein_x=rng.randrange(max(1,width))
            for y in range(height):
                if y%3==0:vein_x=max(0,min(width-1,vein_x+rng.choice((-1,0,1))))
                for x in range(width):
                    emit=None
                    if style=="eye" and face==3:
                        px=(2*x+1-width)/width;py=(2*y+1-height)/height
                        r=hypot(px,py*1.02)
                        iris=hypot(px*1.42,py*1.12)
                        if r>.97:color=(14,27,43)
                        elif r>.78:color=(46,97,122) if py<0 else (27,62,92)
                        elif iris<.29:
                            color=(213,246,255) if abs(px)<.1 else (134,103,238)
                            emit=color
                        elif iris<.60:
                            color=(64,194,240) if (x+y)%2 else (48,145,218)
                            emit=color
                        else:
                            spokes=int((atan2(py,px)+pi)*10/pi)%3
                            color=((22,59,101),(32,85,128),(52,122,159))[spokes]
                        if (x,y)==(width//2-1,height//2-2):color=emit=(232,254,255)
                    else:
                        palette=PALETTES["socket" if style=="eye" else style]
                        tone=2
                        if style in ("hide","muscle"):
                            cells=((x+seed+(y//3)*2)%5,y%3)
                            tone=3 if cells[1]==0 and cells[0]in(1,2,3) else 1 if cells[1]==2 else 2
                        if style in ("carapace","socket","horn"):
                            tone=(3,2,1,1)[(y+abs(x-width//2)+seed)%4]
                        if style=="mouth":tone=0 if x not in (0,width-1) else 1
                        if style=="fang":tone=3 if x<=width//2 else 1
                        if style=="scar":tone=3+(y%4==0)
                        if style=="lid":tone=2 if y else 3
                        if y==0:tone+=1
                        elif y==height-1:tone-=1
                        base=palette[max(0,min(4,tone+shade))]
                        noise=rng.choice((-2,0,0,0,2))
                        color=tuple(max(0,min(255,c+noise)) for c in base)
                        if style in ("hide","muscle","carapace") and width>2 and height>3 and (seed+face)%4==0:
                            if x==vein_x and 0<y<height-1:
                                color=(48,147,203) if y%3 else (96,204,239);emit=color
                        if style=="scar":emit=color
                    skin.putpixel((u+fx+x,v+fy+y),(*color,255))
                    if emit:glow.putpixel((u+fx+x,v+fy+y),(*emit,255))

    def animations(self):
        idle=animation("idle",3,True,{
            "torso":rotations((0,[0,0,-1]),(1.5,[-2,0,1]),(3,[0,0,-1])),
            "head":rotations((0,[0,-3,1]),(1.5,[2,3,-1]),(3,[0,-3,1])),
            "jaw":rotations((0,[0,0,0]),(1.5,[5,0,0]),(3,[0,0,0])),
            "left_arm":rotations((0,[0,0,1]),(1.5,[-1,0,-1]),(3,[0,0,1])),
            "right_arm":rotations((0,[-1,0,-1]),(1.5,[0,0,1]),(3,[-1,0,-1])),
        })
        walk=animation("walk",1,True,{
            "body":("position",[(0,[0,0,0]),(.25,[0,.3,0]),(.5,[0,0,0]),(.75,[0,.3,0]),(1,[0,0,0])]),
            "torso":rotations((0,[1,-4,-2]),(.5,[1,4,2]),(1,[1,-4,-2])),
            "head":rotations((0,[-1,4,1]),(.5,[-1,-4,-1]),(1,[-1,4,1])),
            "left_arm":rotations((0,[17,0,0]),(.5,[-17,0,0]),(1,[17,0,0])),
            "right_arm":rotations((0,[-17,0,0]),(.5,[17,0,0]),(1,[-17,0,0])),
            "left_forearm":rotations((0,[-8,0,0]),(.5,[9,0,0]),(1,[-8,0,0])),
            "right_forearm":rotations((0,[9,0,0]),(.5,[-8,0,0]),(1,[9,0,0])),
            "left_leg":rotations((0,[-19,0,0]),(.5,[19,0,0]),(1,[-19,0,0])),
            "right_leg":rotations((0,[19,0,0]),(.5,[-19,0,0]),(1,[19,0,0])),
            "left_shin":rotations((0,[6,0,0]),(.5,[-6,0,0]),(1,[6,0,0])),
            "right_shin":rotations((0,[-6,0,0]),(.5,[6,0,0]),(1,[-6,0,0])),
        })
        lean=((0,0),(.30,8),(.90,20),(1.45,30),(1.50,8),(1.60,15),(1.90,12),(2.50,0))
        times=sorted(set([round(i*.05,3)for i in range(51)]+[t for t,a in lean]))
        angles=[]
        for t in times:
            i=next((i for i in range(1,len(lean))if lean[i][0]>=t),len(lean)-1)
            t0,a0=lean[i-1];t1,a1=lean[i]
            a=a0+(a1-a0)*(t-t0)/(t1-t0)
            angles.append((t,a))
        # Counter-translate the head around its eye-centred pivot as the torso
        # arches back. The server's locked ray begins at exactly (0,25,-7.5).
        head_frames=[]
        offset_y = EYE_PIVOT[1] - TORSO_PIVOT[1]
        offset_z = EYE_PIVOT[2] - TORSO_PIVOT[2]
        for t,a in angles:
            c,s=cos(radians(a)),sin(radians(a))
            head_frames.extend((
                {"time":t,"rotation":[-a,0,0]},
                {"time":t,"position":[0,round(offset_y*c+offset_z*s-offset_y,5),round(-offset_y*s+offset_z*c-offset_z,5)]},
            ))
        attack={"name":"attack","animation_length":2.5,"loop":False,"bones":{
            "torso":[{"time":t,"rotation":[a,0,0]}for t,a in angles],
            "head":head_frames,
            "jaw":[{"time":t,"rotation":[a,0,0]}for t,a in ((0,0),(.9,8),(1.45,15),(1.5,25),(1.9,20),(2.5,0))],
            "left_arm":[{"time":t,"rotation":[x,0,z]}for t,x,z in ((0,0,0),(.9,-15,-4),(1.45,-19,-5),(1.5,10,3),(1.9,7,2),(2.5,0,0))],
            "right_arm":[{"time":t,"rotation":[x,0,z]}for t,x,z in ((0,0,0),(.9,-15,4),(1.45,-19,5),(1.5,10,-3),(1.9,7,-2),(2.5,0,0))],
            "left_forearm":[{"time":t,"rotation":[x,0,0]}for t,x in ((0,0),(.9,12),(1.45,15),(1.5,-6),(1.9,-4),(2.5,0))],
            "right_forearm":[{"time":t,"rotation":[x,0,0]}for t,x in ((0,0),(.9,12),(1.45,15),(1.5,-6),(1.9,-4),(2.5,0))],
        }}
        for clip in (idle,attack):
            for lid in ("upper_lid","lower_lid"):
                clip["bones"][lid]=[{"time":t,"scale":[1,0,1]}for t in (0,clip["animation_length"])]
        blink=animation("idle_blink",5,True,{lid:("scale",[(0,[1,0,1]),(3.1,[1,0,1]),(3.2,[1,1,1]),
             (3.26,[1,1,1]),(3.4,[1,0,1]),(5,[1,0,1])])for lid in ("upper_lid","lower_lid")})
        return [idle,walk,attack,blink]


def build(editor=True):
    model=Gazer();model.assemble();skin,glow=model.textures();clips=model.animations()
    write(ASSETS/f"textures/entity/{NAME}.png",png_data(skin))
    write(ASSETS/f"textures/entity/{NAME}_glow.png",png_data(glow))
    write(ASSETS/f"models/entity/{NAME}.json",json.dumps({"bones":model.bones,"animations":clips},separators=(",",":")))
    if not editor:return
    mcp=Mcp();mcp.call("create_project",name=NAME,format="bedrock")
    bones=[]
    for b in model.bones:
        item=b.copy()
        if "rotation"in item:
            x,y,z=item["rotation"];item["rotation"]=[-x,y,-z]
        bones.append(item)
    geometry={"format_version":"1.12.0","minecraft:geometry":[{"description":{
        "identifier":"geometry."+NAME,"texture_width":256,"texture_height":256,
        "visible_bounds_width":4,"visible_bounds_height":4,"visible_bounds_offset":[0,1.5,0]},"bones":bones}]}
    script="""(async()=>{
      Undo.initEdit({elements:[],outliner:true,textures:[],animations:[]});const nativeBones = GEO["minecraft:geometry"][0].bones;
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
      Project.texture_width=256;Project.texture_height=256;
      const t=new Texture({name:'nothic_plaguegazer',folder:'entity',namespace:'gct_additions'}).fromDataURL('data:image/png;base64,'+require('fs').readFileSync(SKIN).toString('base64')).add(false);
      Cube.all.forEach(c=>Object.values(c.faces).forEach(f=>f.texture=t.uuid));
      for(const clip of CLIPS){const a=new Animation({name:clip.name,length:clip.animation_length,loop:clip.loop?'loop':'once'}).add();
        for(const [n,frames]of Object.entries(clip.bones)){const g=Group.all.find(g=>g.name===n);const ba=a.getBoneAnimator(g);
          for(const f of frames){const ch=['rotation','position','scale'].find(c=>f[c]);const v=f[ch];
            ba.addKeyframe({channel:ch,time:f.time,interpolation:'linear',data_points:[{x:v[0],y:v[1],z:v[2]}]});}}}
      Canvas.updateAll();Undo.finishEdit('Build Nothic Plaguegazer and anchored eye animations');Project.save_path=FILE;
      return {bones:Group.all.length,cubes:Cube.all.length,animations:Animation.all.map(a=>a.name)};
    })()""".replace("GEO",json.dumps(geometry)).replace("SKIN",json.dumps(str(ASSETS/f"textures/entity/{NAME}.png"))).replace("CLIPS",json.dumps([editor_clip(c)for c in clips])).replace("FILE",json.dumps(str(PROJECT)))
    print(result(mcp,script));write(PROJECT,result(mcp,"({content:Codecs.project.compile()})")["content"])
    result(mcp,"(()=>{Project.saved=true;return true;})()")


def previews():
    mcp=Mcp();view_name="plaguegazer_export"
    mcp.call("create_offscreen_view",id=view_name,width=900,height=900,antialias=False)
    view="Preview.all.find(p=>p.id==='mcp_offscreen_"+view_name+"')"
    def capture(clip,time,camera,size=900):
        script="""(async()=>{Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name===CLIP);a.select();a.playing=true;
          Timeline.setTime(TIME);Animator.preview();const v=VIEW;v.camera.position.set(...CAMERA);v.controls.target.set(0,18,0);
          v.camPers.fov=35;v.camPers.updateProjectionMatrix();return true;})()""".replace("CLIP",json.dumps(clip)).replace("TIME",str(time)).replace("VIEW",view).replace("CAMERA",json.dumps(camera))
        result(mcp,script)
        data=result(mcp,"new Promise(resolve=>Screencam.screenshotPreview("+view+",{width:"+str(size)+",height:"+str(size)+"},url=>resolve({image:url})))")
        return Image.open(io.BytesIO(base64.b64decode(data["image"].split(",")[1]))).convert("RGBA")
    try:
        sheet=Image.new("RGB",(1200,1260),(16,22,35));draw=ImageDraw.Draw(sheet);font=ImageFont.truetype("C:/Windows/Fonts/msyh.ttc",24)
        poses=(("front","idle",0,[51,34,-83],"低伏闲置 · 正面"),("back","idle",0,[51,34,83],"闲置 · 背面"),
               ("charge","attack",1.43,[51,34,-83],"后弓蓄力 · 锁定方向"),("fire","attack",1.55,[51,34,-83],"独眼喷射动作"))
        for i,(name,clip,t,camera,label)in enumerate(poses):
            pic=capture(clip,t,camera);write(PREVIEWS/(name+".png"),png_data(pic))
            tile=Image.new("RGBA",pic.size,(16,22,35,255));tile.alpha_composite(pic)
            tile=tile.convert("RGB").resize((590,590),Image.Resampling.NEAREST);x,y=i%2*600+5,i//2*630
            sheet.paste(tile,(x,y));draw.text((x+24,y+590),label,font=font,fill=(154,208,235))
        sheet.save(PREVIEWS/f"{NAME}_preview.png")
        frames=[]
        for i in range(51):
            pic=capture("attack",i/20,[51,34,-83],600);tile=Image.new("RGBA",pic.size,(16,22,35,255));tile.alpha_composite(pic);frames.append(tile.convert("RGB"))
        frames[0].save(PREVIEWS/f"{NAME}_attack.gif",save_all=True,append_images=frames[1:],duration=50,loop=0,disposal=2)
        result(mcp,"(()=>{Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name==='idle');a.select();a.playing=true;Timeline.setTime(0);Animator.preview();const v=Preview.selected;v.camera.position.set(51,33,-83);v.controls.target.set(0,18,0);v.camPers.fov=35;v.camPers.updateProjectionMatrix();Interface.getModeData().left_bar_width=250;Interface.getModeData().right_bar_width=260;resizeWindow();return true;})()")
        write(PROJECT,result(mcp,"({content:Codecs.project.compile()})")["content"]);result(mcp,"(()=>{Project.saved=true;return true;})()")
    finally:
        try:mcp.call("delete_offscreen_view",view=view_name)
        except RuntimeError as failure:
            if "onContextMenu is not defined"not in str(failure):raise
            result(mcp,"(()=>{const v="+view+";if(v){v.renderer.dispose();v.canvas.remove();Preview.all.remove(v);}return true;})()")


if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument("--assets-only",action="store_true");parser.add_argument("--previews-only",action="store_true")
    args=parser.parse_args()
    if args.previews_only:previews()
    else:build(not args.assets_only)
