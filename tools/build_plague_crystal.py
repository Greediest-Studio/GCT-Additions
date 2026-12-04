"""Draw original pixel assets and construct the rift's animated crystals in Blockbench MCP."""
import argparse
import base64
import io
import json
from math import hypot
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFont
from build_beholders import Beholder, editor_clip, png_data
from build_starland_mobs import Mcp, animation, rotations, write

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
NAME = 'plague_crystal'
PROJECT = ROOT / 'tools/rift_crystal_models' / (NAME + '.bbmodel')
PREVIEWS = ROOT / 'build/rift-crystal-previews'
RESOLUTION = 128
PALETTES = {
    'shell': ((15,26,31),(30,45,49),(52,69,68),(82,100,91),(121,140,122)),
    'facet': ((37,53,57),(61,80,81),(91,113,108),(133,154,139),(189,205,179)),
    'dark': ((9,18,26),(17,31,39),(29,48,55),(46,67,72),(72,95,95)),
    'vein': ((13,65,115),(23,110,162),(42,163,211),(98,211,240),(196,251,255)),
}


class Crystal(Beholder):
    def __init__(self):
        super().__init__(NAME, False)

    def assemble(self):
        body=self.bone('body',(0,17,0),None)
        # The central shard is a chipped, faceted mineral rather than a crystal on a pedestal.
        core=self.bone('core',(0,17,0),'body',(0,38,-5))
        self.box(core,(-4,12,-3),(8,11,6),'shell')
        self.box(core,(-3,10,-2),(6,4,4),'shell')
        self.box(core,(-3,22,-2),(6,4,4),'facet')
        for side in (-1,1):
            facet=self.bone('left_facet' if side<0 else 'right_facet',(side*3,17,0),'core',(0,0,side*22))
            self.box(facet,(side*3-1.5,13,-2),(3,8,4),'facet' if side>0 else 'shell')
        face=self.bone('front_ridge',(0,17,-2),'core',(0,0,5))
        self.box(face,(-1.5,12,-4),(3,10,3),'facet')
        self.box(face,(-.5,14,-4.25),(1,7,1),'vein')
        rear=self.bone('rear_ridge',(0,17,2),'core',(0,0,-13))
        self.box(rear,(-2,13,1),(4,8,3),'dark')
        self.box(rear,(.5,15,3.25),(1,5,1),'vein')
        # Long opposing, asymmetric points match the original's narrow hovering silhouette.
        lower=self.bone('lower_point',(-.3,12,0),'body',(0,-8,-5))
        self.box(lower,(-2.5,7,-2),(5,7,4),'shell')
        self.box(lower,(-1.5,3,-1),(3,5,2),'facet')
        self.box(lower,(-.5,0,-.5),(1,4,1),'facet')
        self.box(lower,(-.5,8,-2.2),(1,5,1),'vein')
        upper=self.bone('upper_point',(.5,23,.5),'body',(4,12,6))
        self.box(upper,(-1.5,22,-1.5),(4,5,4),'shell')
        self.box(upper,(-.5,26,-.5),(2,6,2),'facet')
        self.box(upper,(0,31,0),(1,5,1),'facet')
        self.box(upper,(.5,26,-.75),(1,5,1),'vein')
        off=self.bone('splinter',(-2.4,22,1.6),'body',(-8,0,11))
        self.box(off,(-3.4,23,.6),(2,8,2),'dark')
        self.box(off,(-2.9,30,1.1),(1,4,1),'facet')
        # Interrupted seams provide luminous details without painting the whole shell blue.
        self.box(core,(-4.1,15,-1),(1,5,1),'vein')
        self.box(core,(3.2,16,1),(1,4,1),'vein')

    def textures(self):
        skin=Image.new('RGBA',(RESOLUTION,RESOLUTION));glow=Image.new('RGBA',skin.size)
        x=y=row=0
        for seed,(cube,style) in enumerate(sorted(self.boxes,key=lambda p:-(p[0]['size'][1]+p[0]['size'][2]))):
            w,h,d=cube['size'];span=2*(w+d);rows=h+d
            if x+span>RESOLUTION:x,y,row=0,y+row,0
            if y+rows>RESOLUTION:raise ValueError('Crystal UV overflow')
            cube['uv']=[x,y];self.paint_surface(skin,(x,y),(w,h,d),style,seed,glow)
            x+=span;row=max(row,rows)
        return skin,glow

    def paint_surface(self,skin,uv,size,style,seed,glow):
        u,v=uv;w,h,d=size
        faces=((d,0,w,d,1),(d+w,0,w,d,-1),(0,d,d,h,-1),(d,d,w,h,1),(d+w,d,d,h,-1),(2*d+w,d,w,h,0))
        for face,(fx,fy,width,height,shade) in enumerate(faces):
            rng=Random(90443+seed*97+face*3)
            path=max(0,min(width-1,width//2))
            for py in range(height):
                if py%4==0:path=max(0,min(width-1,path+rng.choice((-1,0,1))))
                for px in range(width):
                    # Sharp planes use grouped colors, with sparse chips instead of continuous noise.
                    tone=2+shade
                    if style!='vein':
                        tone+=(px*2<width)-(px*2>width)
                        if (py+seed)%7 in (0,1) and px>=width//2:tone-=1
                        if py==0:tone+=1
                        if py==height-1:tone-=1
                        if rng.randrange(19)==0:tone+=rng.choice((-1,1))
                    else:tone=2+(px+py+seed)%3
                    tone=max(0,min(4,tone))
                    color=PALETTES[style][tone];light=None
                    if style=='vein':light=color
                    elif width>=4 and height>=6 and (seed+face)%3==0 and px==path and 1<py<height-1 and py%5!=0:
                        color=(35,135,181) if py%3 else (107,216,239);light=color
                    point=(u+fx+px,v+fy+py)
                    skin.putpixel(point,(*color,255))
                    if light:glow.putpixel(point,(*light,255))

    def animations(self):
        idle=animation('idle',4,True,{
            'body':('position',[(0,[0,0,0]),(1,[0,.9,0]),(2,[0,0,0]),(3,[0,-.9,0]),(4,[0,0,0])]),
            'core':rotations((0,[0,-4,0]),(2,[0,4,0]),(4,[0,-4,0])),
            'upper_point':rotations((0,[0,0,-1]),(2,[0,0,1]),(4,[0,0,-1])),
            'lower_point':rotations((0,[0,0,1]),(2,[0,0,-1]),(4,[0,0,1])),
        })
        hurt=animation('hurt',.5,False,{
            'body':rotations((0,[0,0,0]),(.08,[0,0,7]),(.16,[0,0,-5]),(.27,[0,0,3]),(.5,[0,0,0])),
            'core':rotations((0,[0,0,0]),(.1,[0,15,0]),(.25,[0,-7,0]),(.5,[0,0,0])),
            'upper_point':rotations((0,[0,0,0]),(.1,[-6,0,-4]),(.5,[0,0,0])),
            'lower_point':rotations((0,[0,0,0]),(.1,[6,0,4]),(.5,[0,0,0])),
        })
        return [idle,hurt]


def pearl():
    image=Image.new('RGBA',(16,16));rng=Random(44319)
    for y in range(16):
        for x in range(16):
            dx=(x-7.2)/5.5;dy=(y-8.0)/5.3
            r=hypot(dx,dy)
            if r>1.03:continue
            if r>.89:color=(10,25,42)
            elif r>.72:color=(21,48,64) if x>7 else (43,77,88)
            else:
                # A pale crystalline heart winds upward into the flame under its shell.
                flame=abs(x-7.5-.65*(y-8))<1.6 and 4<=y<=11
                if flame:color=(171,246,255) if abs(x-7.2)<.8 else (74,197,246)
                else:
                    colors=((17,56,93),(23,79,122),(30,112,159),(48,151,188))
                    tone=max(0,min(3,int((1-r)*3)+(1 if x<7 and y<8 else 0)))
                    color=colors[tone]
                    if rng.randrange(14)==0:color=tuple(min(255,c+10) for c in color)
            image.putpixel((x,y),(*color,255))
    for x,y,c in [(4,5,(181,234,231)),(5,4,(114,190,205)),(4,6,(96,172,189)),(6,3,(57,121,154)),(8,4,(45,168,221)),(9,3,(107,228,255)),(9,2,(172,247,255)),(10,1,(68,180,231)),(9,5,(125,233,253)),(12,10,(28,107,149)),(11,12,(51,153,185))]:
        image.putpixel((x,y),(*c,255))
    write(ASSETS/'textures/items/plagueflame_pearl.png',png_data(image))
    write(ASSETS/'models/item/plagueflame_pearl.json',json.dumps({'parent':'item/generated','textures':{'layer0':'gct_additions:items/plagueflame_pearl'}},indent=2))
    return image


def result(mcp,code):
    payload=mcp.call('risky_eval',code=code)
    return json.loads(next(x['text'] for x in payload if x['type']=='text'))


def build(editor=True):
    model=Crystal();model.assemble();skin,glow=model.textures();clips=model.animations();item=pearl()
    write(ASSETS/f'textures/entity/{NAME}.png',png_data(skin));write(ASSETS/f'textures/entity/{NAME}_glow.png',png_data(glow))
    data={'texture_width':RESOLUTION,'texture_height':RESOLUTION,'bones':model.bones,'animations':clips}
    write(ASSETS/f'models/entity/{NAME}.json',json.dumps(data,separators=(',',':')))
    PREVIEWS.mkdir(parents=True,exist_ok=True)
    item.resize((256,256),Image.Resampling.NEAREST).save(PREVIEWS/'plagueflame_pearl.png')
    if not editor:return model
    mcp=Mcp();mcp.call('create_project',name=NAME,format='bedrock')
    native=[]
    for bone in model.bones:
        b=bone.copy()
        if 'rotation' in b:
            x,y,z=b['rotation'];b['rotation']=[-x,y,-z]
        native.append(b)
    code="""(() => {
      Undo.initEdit({elements:[],outliner:true,textures:[],animations:[]});
      const groups=new Map(),project=Project;
      for(const b of BONES){const p=b.pivot,r=b.rotation||[0,0,0];
        const g=new Group({name:b.name,origin:[-p[0],p[1],p[2]],rotation:[-r[0],r[1],r[2]]});
        g.addTo(b.parent?groups.get(b.parent):null).init();groups.set(b.name,g);
        for(const c of b.cubes||[]){const o=c.origin,s=c.size;
          new Cube({name:b.name,from:[-o[0]-s[0],o[1],o[2]],to:[-o[0],o[1]+s[1],o[2]+s[2]],origin:g.origin,box_uv:true,uv_offset:c.uv,autouv:0}).addTo(g).init();}}
      project.select();Project.texture_width=128;Project.texture_height=128;
      const tex=new Texture({name:'plague_crystal',folder:'entity',namespace:'gct_additions'}).fromDataURL('data:image/png;base64,'+require('fs').readFileSync(SKIN).toString('base64')).add(false);
      Cube.all.forEach(c=>Object.values(c.faces).forEach(f=>f.texture=tex.uuid));
      for(const clip of CLIPS){const a=new Animation({name:clip.name,length:clip.animation_length,loop:clip.loop?'loop':'once'}).add();
        for(const [name,frames] of Object.entries(clip.bones)){const animator=a.getBoneAnimator(groups.get(name));
          for(const frame of frames){const channel=['rotation','position','scale'].find(c=>frame[c]);const p=frame[channel];animator.addKeyframe({channel,time:frame.time,interpolation:'linear',data_points:[{x:p[0],y:p[1],z:p[2]}]});}}}
      Canvas.updateAll();Undo.finishEdit('Build rift plague crystal with pixel skin and idle/hit animation');
      return {bones:Group.all.length,cubes:Cube.all.length,animations:Animation.all.map(a=>a.name)};
    })()""".replace('BONES',json.dumps(native)).replace('SKIN',json.dumps(str(ASSETS/f'textures/entity/{NAME}.png'))).replace('CLIPS',json.dumps([editor_clip(c) for c in clips]))
    print(result(mcp,code));write(PROJECT,result(mcp,'({content:Codecs.project.compile()})')['content'])
    result(mcp,'(() => {Project.save_path='+json.dumps(str(PROJECT))+';Project.saved=true;return true;})()')
    return model


def previews():
    mcp=Mcp();name='plague_crystal_export'
    mcp.call('create_offscreen_view',id=name,width=720,height=720,antialias=False)
    view="Preview.all.find(p=>p.id==='mcp_offscreen_plague_crystal_export')"
    def capture(clip,time,camera=(45,28,-70),size=720):
        code="""(() => {Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name===CLIP);a.select();a.playing=true;Timeline.setTime(TIME);Animator.preview();
          const v=VIEW;v.camera.position.set(...CAM);v.controls.target.set(0,18,0);v.camPers.fov=35;v.camPers.updateProjectionMatrix();return true;})()""".replace('CLIP',json.dumps(clip)).replace('TIME',str(time)).replace('VIEW',view).replace('CAM',json.dumps(camera))
        result(mcp,code)
        data=result(mcp,'new Promise(resolve=>Screencam.screenshotPreview('+view+',{width:'+str(size)+',height:'+str(size)+'},url=>resolve({image:url})))')
        return Image.open(io.BytesIO(base64.b64decode(data['image'].split(',')[1]))).convert('RGBA')
    def backdrop(image):
        canvas=Image.new('RGBA',image.size,(13,22,32,255));canvas.alpha_composite(image);return canvas.convert('RGB')
    try:
        contact=Image.new('RGB',(1200,500),(13,22,32));draw=ImageDraw.Draw(contact)
        font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',24)
        for i,(tag,clip,time,camera,label) in enumerate([
            ('front','idle',0,(42,28,-70),'瘟疫水晶 · 闲置'),('back','idle',0,(42,28,70),'背面 · 碎裂晶面'),('hurt','hurt',.10,(42,28,-70),'受击 · 能量脉冲')]):
            image=capture(clip,time,camera);write(PREVIEWS/(tag+'.png'),png_data(image))
            contact.paste(backdrop(image).resize((390,390),Image.Resampling.NEAREST),(i*400+5,20))
            draw.text((i*400+20,435),label,font=font,fill=(149,214,236))
        contact.save(PREVIEWS/'plague_crystal_preview.png')
        frames=[backdrop(capture('idle',i/10,size=480)) for i in range(40)]
        frames[0].save(PREVIEWS/'plague_crystal_idle.gif',save_all=True,append_images=frames[1:],duration=100,loop=0,disposal=2)
        result(mcp,"(() => {Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name==='idle');a.select();a.playing=true;Timeline.setTime(0);Animator.preview();const v=Preview.selected;v.camera.position.set(42,28,-70);v.controls.target.set(0,18,0);v.camPers.fov=35;v.camPers.updateProjectionMatrix();resizeWindow();return true;})()")
        write(PROJECT,result(mcp,'({content:Codecs.project.compile()})')['content'])
        result(mcp,'(() => {Project.saved=true;return true;})()')
    finally:
        try:mcp.call('delete_offscreen_view',view=name)
        except RuntimeError as error:
            if 'onContextMenu is not defined' not in str(error):raise
            result(mcp,'(() => {const v='+view+';if(v){v.renderer.dispose();v.canvas.remove();Preview.all.remove(v);}return true;})()')


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--assets-only',action='store_true');parser.add_argument('--previews-only',action='store_true')
    args=parser.parse_args()
    if args.previews_only:previews()
    else:
        m=build(not args.assets_only)
        print(f'{len(m.bones)} bones, {len(m.boxes)} cubes, atlas{RESOLUTION}, idle/hurt clips')
        if not args.assets_only:previews()
