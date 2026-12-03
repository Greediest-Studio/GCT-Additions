"""Pixel-paint a new five-block aberration and build its animated rig in Blockbench MCP."""
import argparse
import base64
import io
import json
from math import cos, hypot, pi, sin
from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFont
from build_beholders import Beholder, editor_clip, png_data
from build_starland_mobs import Mcp, animation, rotations, write

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
NAME = 'plaguechanged_maw'
PROJECT = ROOT / 'tools/maw_models' / (NAME + '.bbmodel')
PREVIEWS = ROOT / 'build/maw-previews'
RESOLUTION = 512
PALETTES = {
    'hide': [(17,26,38),(28,42,57),(43,62,79),(61,83,100),(84,109,123)],
    'muscle': [(24,24,44),(39,36,61),(57,51,79),(78,70,99),(104,95,121)],
    'chitin': [(7,15,25),(15,28,41),(27,44,59),(43,65,78),(65,90,98)],
    'spine': [(19,30,44),(39,53,65),(67,83,88),(110,125,119),(167,179,155)],
    'gum': [(24,12,28),(43,21,44),(64,32,62),(87,46,81),(114,64,102)],
    'mouth': [(2,5,12),(5,10,23),(10,17,35),(18,30,53),(29,50,75)],
    'tooth': [(65,82,87),(102,120,116),(146,163,148),(185,198,175),(219,226,200)],
    'throat': [(6,35,80),(13,72,140),(26,121,191),(65,188,233),(156,237,255)],
    'vein': [(9,41,88),(18,80,146),(33,132,203),(79,197,241),(173,242,255)],
    'cloth': [(8,11,22),(18,21,35),(30,32,47),(44,44,61),(61,58,76)],
    'eye': [(25,42,55),(66,94,105),(121,154,152),(173,194,176),(211,224,197)],
}


class Maw(Beholder):
    def __init__(self):
        super().__init__(NAME, False)

    def spike(self, parent, name, start, length, width, rotation):
        b = self.bone(name, start, parent, rotation)
        x,y,z = start
        self.box(b,(x-width/2,y-1,z-width/2),(width,max(2,length-2),width),'chitin')
        middle=max(2,width-2)
        self.box(b,(x-middle/2,y+length-3,z-middle/2),(middle,3,middle),'spine')
        self.box(b,(x-.5,y+length-.5,z-.5),(1,2,1),'tooth')

    def fang(self, parent, name, x, y, z, length, upper=True, angle=0):
        b=self.bone(name,(x,y,z),parent,(0,0,angle))
        self.box(b,(x-1.5,y-length if upper else y,z-1.5),(3,length-1,3),'tooth')
        self.box(b,(x-.5,y-length-1 if upper else y+length-1,z-1),(1,2,2),'tooth')

    def assemble(self):
        body=self.bone('body',(0,37,0),None)
        self.box(body,(-13,33,-7),(26,11,17),'muscle')
        self.box(body,(-15,35,-6),(30,7,16),'hide')
        self.box(body,(-11,32,-8),(22,5,17),'chitin')
        # A few hanging membranes echo the decayed waist in the reference.
        for i in range(7):
            x=-12+i*3.5
            b=self.bone(f'waist_membrane_{i}',(x,35,-7),'body',(0,0,(i%3-1)*6))
            self.box(b,(x-1,20+(i%3)*2,-8),(2,15-(i%3)*2,1),'cloth')
        torso=self.bone('torso',(0,40,0),'body')
        self.box(torso,(-15,41,-7),(30,17,20),'muscle')
        self.box(torso,(-20,50,-5),(40,13,20),'hide')
        self.box(torso,(-17,57,-3),(34,10,18),'chitin')
        self.box(torso,(-12,43,9),(24,19,8),'chitin')
        self.box(torso,(-8,59,10),(16,10,7),'hide')
        for side in (-1,1):
            self.box(torso,(side*13-5,42,-10),(10,10,5),'muscle')
            self.box(torso,(side*15-5,51,-9),(10,12,5),'chitin')
            for j in range(3):
                self.box(torso,(side*(14-j)-2,44+j*5,-11-j),(4,3,3),'hide')
        for i,y in enumerate((44,50,56,62)):
            self.box(torso,(-3,y,16),(6,3,3),'spine')
            self.spike('torso',f'back_spine_{i}',(0,y+2,16),7+i,4,(60,0,0))
        for side,prefix in ((1,'left'),(-1,'right')):
            shoulder=self.bone(prefix+'_arm',(side*21,60,2),'torso',(4,0,side*8))
            self.box(shoulder,(side*21-7,45,-5),(14,17,14),'muscle')
            self.box(shoulder,(side*21-8,55,-6),(16,10,16),'chitin')
            self.box(shoulder,(side*22-6,44,-6),(12,12,13),'hide')
            for j in range(3):
                self.spike(prefix+'_arm',prefix+f'_shoulder_spine_{j}',
                           (side*(22+j*2),61-j*2,5+j*3),7-j,4,(18,0,-side*(25+j*13)))
            fore=self.bone(prefix+'_forearm',(side*23,45,1),prefix+'_arm',(-12,0,side*4))
            self.box(fore,(side*23-5,29,-4),(10,17,11),'hide')
            self.box(fore,(side*23-6,29,3),(12,14,6),'chitin')
            self.box(fore,(side*23-4,31,-6),(8,11,3),'muscle')
            self.spike(prefix+'_forearm',prefix+'_elbow_hook',(side*24,43,6),8,4,(55,0,-side*12))
            hand=self.bone(prefix+'_hand',(side*23,30,-1),prefix+'_forearm')
            self.box(hand,(side*23-5,24,-5),(10,7,9),'hide')
            for finger in range(3):
                x=side*23-3.5+finger*3.5
                digit=self.bone(prefix+f'_claw_{finger}',(x,26,-4),prefix+'_hand',(-15,0,(finger-1)*5))
                self.box(digit,(x-1,20-finger%2,-6),(2,7,3),'hide')
                self.box(digit,(x-.5,17-finger%2,-8),(1,4,3),'tooth')
            self.box(hand,(side*28-1,24,-2),(2,5,4),'hide')
            self.box(hand,(side*28-.5,21,-3),(1,4,2),'tooth')
            leg=self.bone(prefix+'_leg',(side*10,36,1),'body',(-4,0,side*3))
            self.box(leg,(side*10-6,23,-5),(12,15,13),'muscle')
            self.box(leg,(side*10-6,27,-6),(12,9,5),'hide')
            self.box(leg,(side*10-5,21,-7),(10,7,7),'chitin')
            shin=self.bone(prefix+'_shin',(side*10,23,0),prefix+'_leg',(7,0,0))
            self.box(shin,(side*10-4,7,-2),(8,17,9),'hide')
            self.box(shin,(side*10-4,10,-4),(8,11,4),'chitin')
            foot=self.bone(prefix+'_foot',(side*10,7,0),prefix+'_shin')
            self.box(foot,(side*10-5,1,-9),(10,7,15),'hide')
            self.box(foot,(side*10-4,0,-11),(8,4,8),'chitin')
            for i in range(3):
                self.box(foot,(side*10-3+i*3,0,-14-i%2),(2,3,6),'tooth')
        # The head is the enormous mouth: no ordinary humanoid face or eye pair.
        head=self.bone('head',(0,58,0),'torso')
        self.box(head,(-14,46,-4),(28,25,17),'hide')
        self.box(head,(-12,69,-3),(24,6,14),'chitin')
        self.box(head,(-16,49,-11),(5,23,14),'hide')
        self.box(head,(11,49,-11),(5,23,14),'hide')
        self.box(head,(-11,72,-11),(22,3,15),'gum')
        self.box(head,(-12,47,-14),(24,25,4),'mouth')
        self.box(head,(-9,51,-15),(18,18,2),'mouth')
        # A broken, glowing blue gullet sits behind the silhouetted teeth.
        self.box(head,(-3,54,-16),(6,10,1),'throat')
        self.box(head,(-1,56,-17),(2,6,1),'vein')
        for side in (-1,1):
            self.box(head,(side*13-2,48,-17),(4,23,6),'gum')
            self.box(head,(side*15-2,54,-14),(4,12,5),'chitin')
            self.box(head,(side*11-2,69,-17),(4,5,5),'gum')
        self.box(head,(-11,70,-19),(22,4,5),'gum')
        jaw=self.bone('jaw',(0,47,-4),'head')
        self.box(jaw,(-12,43,-18),(24,5,16),'gum')
        self.box(jaw,(-10,40,-14),(20,5,13),'chitin')
        self.box(jaw,(-8,46,-17),(16,2,8),'mouth')
        self.box(jaw,(-4,47,-15),(8,2,4),'throat')
        for i,x in enumerate((-10,-7,-4,-1,2,5,8,11)):
            self.fang('head',f'upper_fang_{i}',x,71,-19,7+(i%3),True,-x*.8)
        for i,x in enumerate((-9,-6,-3,0,3,6,9)):
            self.fang('jaw',f'lower_fang_{i}',x,47,-19,5+(i%3),False,x*.7)
        for side in (-1,1):
            for j,y in enumerate((53,60,66)):
                self.fang('head',f'side_fang_{side}_{j}',side*13,y,-18,5+j%2,True,side*65)
        for i,(x,y,z,length,angle) in enumerate(((-10,72,3,7,23),(-4,74,7,5,8),(4,74,7,5,-8),(10,72,3,7,-23))):
            self.spike('head',f'crown_spine_{i}',(x,y,z),length,4,(10,0,angle))
        # One vestigial asymmetric eye nodule sits outside the mouth, like the reference.
        nodule=self.bone('vestigial_eye',(17,57,-7),'torso',(0,14,-8))
        self.box(nodule,(13,53,-11),(8,8,5),'hide')
        self.box(nodule,(14,54,-12),(6,6,2),'eye')

    def textures(self):
        skin=Image.new('RGBA',(RESOLUTION,RESOLUTION));glow=Image.new('RGBA',skin.size)
        x=y=row=0
        for seed,(cube,style) in enumerate(sorted(self.boxes,key=lambda p:-(p[0]['size'][1]+p[0]['size'][2]))):
            w,h,d=cube['size'];span=2*(w+d);rows=h+d
            if x+span>RESOLUTION:x,y,row=0,y+row,0
            if y+rows>RESOLUTION:raise ValueError('Maw UV overflow')
            cube['uv']=[x,y];self.paint_surface(skin,(x,y),(w,h,d),style,seed,glow)
            x+=span;row=max(row,rows)
        return skin,glow

    def paint_surface(self,skin,uv,size,style,seed,glow):
        u,v=uv;w,h,d=size
        faces=((d,0,w,d,1),(d+w,0,w,d,-1),(0,d,d,h,-1),(d,d,w,h,0),(d+w,d,d,h,0),(2*d+w,d,w,h,-1))
        for face,(fx,fy,width,height,shade) in enumerate(faces):
            rng=Random(471203+seed*71+face)
            path=width//2+(seed%3-1)
            veins={}
            if style in ('hide','muscle','chitin') and width>4 and height>7:
                for py in range(1,height-1):
                    if py%3==0:path=max(1,min(width-2,path+rng.choice((-1,0,1))))
                    if (seed+face)%3==0 or style=='chitin' and seed%2==0:
                        veins[path,py]=py%7!=0
            for py in range(height):
                for px in range(width):
                    palette=PALETTES[style];light=None
                    if style=='eye' and face==3:
                        dx=(px+.5-width/2)/(width/2);dy=(py+.5-height/2)/(height/2)
                        radius=hypot(dx,dy)
                        if radius>.95:color=PALETTES['hide'][1]
                        elif abs(dx)<.19 and abs(dy)<.62:color=(8,23,37)
                        elif radius<.53:color=(59,169,219);light=color if radius<.42 else None
                        else:color=palette[3 if py<height/2 else 2]
                    else:
                        tone=2
                        if style=='hide':tone=(2,2,3,2,1,2)[(py//2+(px+seed)//4)%6]
                        elif style=='muscle':tone=(1,2,3,2,1)[(py+(px+seed)//5)%5]
                        elif style=='chitin':tone=(3,2,2,1,1)[(py+abs((px+seed)%9-4))%5]
                        elif style in ('tooth','spine'):tone=3 if px<max(1,width//2) else 1
                        elif style=='gum':tone=1+(px//3+py//4+seed)%3
                        elif style=='mouth':tone=0 if 0<px<width-1 else 1
                        elif style=='cloth':tone=1+(px//2+seed)%2
                        elif style in ('vein','throat'):tone=2+(px+py+seed)%3
                        if py==0:tone+=1
                        elif py==height-1:tone-=1
                        tone=max(0,min(4,tone+shade))
                        color=palette[tone]
                        delta=rng.choice((-3,0,0,0,0,3))
                        color=tuple(max(0,min(255,c+delta)) for c in color)
                        if (px,py) in veins:
                            color=(31,101,164) if not veins[px,py] else (56,151,211)
                            light=color if veins[px,py] else None
                        if style in ('vein','throat'):light=color
                        if style=='mouth' and face==3 and width>10 and py%8 in (1,2) and px in (2,width-3):
                            color=(30,86,140);light=color
                    point=u+fx+px,v+fy+py
                    skin.putpixel(point,(*color,255))
                    if light:glow.putpixel(point,(*light,255))

    def animations(self):
        idle=animation('idle',3,True,{
            'torso':rotations((0,[0,0,-1]),(1.5,[-1,0,1]),(3,[0,0,-1])),
            'jaw':rotations((0,[0,0,0]),(1.5,[5,0,0]),(3,[0,0,0])),
            'left_arm':rotations((0,[2,0,1]),(1.5,[-2,0,-1]),(3,[2,0,1])),
            'right_arm':rotations((0,[-2,0,-1]),(1.5,[2,0,1]),(3,[-2,0,-1])),
        })
        walk=animation('walk',1.2,True,{
            'body':('position',[(0,[0,0,0]),(.3,[0,1,0]),(.6,[0,0,0]),(.9,[0,1,0]),(1.2,[0,0,0])]),
            'torso':rotations((0,[3,-4,-2]),(.6,[3,4,2]),(1.2,[3,-4,-2])),
            'head':rotations((0,[-2,3,1]),(.6,[-2,-3,-1]),(1.2,[-2,3,1])),
            'left_leg':rotations((0,[23,0,0]),(.6,[-23,0,0]),(1.2,[23,0,0])),
            'right_leg':rotations((0,[-23,0,0]),(.6,[23,0,0]),(1.2,[-23,0,0])),
            'left_shin':rotations((0,[-5,0,0]),(.3,[10,0,0]),(.6,[0,0,0]),(1.2,[-5,0,0])),
            'right_shin':rotations((0,[0,0,0]),(.6,[-5,0,0]),(.9,[10,0,0]),(1.2,[0,0,0])),
            'left_arm':rotations((0,[-16,0,-2]),(.6,[17,0,2]),(1.2,[-16,0,-2])),
            'right_arm':rotations((0,[17,0,2]),(.6,[-16,0,-2]),(1.2,[17,0,2])),
        })
        melee=animation('melee',1,False,{
            'torso':rotations((0,[0,0,0]),(.35,[-4,-20,-6]),(.5,[12,22,9]),(.7,[5,12,4]),(1,[0,0,0])),
            'head':rotations((0,[0,0,0]),(.35,[-4,12,0]),(.5,[4,-10,0]),(1,[0,0,0])),
            'right_arm':rotations((0,[0,0,0]),(.35,[-65,-20,-18]),(.5,[30,25,38]),(.7,[18,10,18]),(1,[0,0,0])),
            'right_forearm':rotations((0,[0,0,0]),(.35,[-38,0,0]),(.5,[-8,0,0]),(1,[0,0,0])),
            'left_arm':rotations((0,[0,0,0]),(.35,[8,0,10]),(.5,[-15,-10,-12]),(1,[0,0,0])),
            'jaw':rotations((0,[0,0,0]),(.35,[10,0,0]),(.5,[20,0,0]),(1,[0,0,0])),
        })
        times=(0,.45,1.2,1.5,1.6,1.8,2.15,2.5)
        def r(values):return ('rotation',list(zip(times,values)))
        slam=animation('slam',2.5,False,{
            'torso':r([[0,0,0],[-5,0,0],[-13,0,0],[-15,0,0],[28,0,0],[23,0,0],[6,0,0],[0,0,0]]),
            'head':r([[0,0,0],[-7,0,0],[-10,0,0],[-10,0,0],[10,0,0],[7,0,0],[3,0,0],[0,0,0]]),
            'left_arm':r([[0,0,0],[-65,0,-16],[-145,0,-12],[-150,0,-10],[25,0,-12],[20,0,-12],[6,0,-5],[0,0,0]]),
            'right_arm':r([[0,0,0],[-65,0,16],[-145,0,12],[-150,0,10],[25,0,12],[20,0,12],[6,0,5],[0,0,0]]),
            'left_forearm':r([[0,0,0],[-12,0,0],[-38,0,0],[-40,0,0],[8,0,0],[8,0,0],[0,0,0],[0,0,0]]),
            'right_forearm':r([[0,0,0],[-12,0,0],[-38,0,0],[-40,0,0],[8,0,0],[8,0,0],[0,0,0],[0,0,0]]),
            'jaw':r([[0,0,0],[5,0,0],[15,0,0],[17,0,0],[24,0,0],[20,0,0],[7,0,0],[0,0,0]]),
        })
        volley=animation('volley',4.2,False,{
            'head':rotations((0,[0,0,0]),(1.8,[70,0,0]),(3.3,[70,0,0]),(4.2,[0,0,0])),
            'jaw':rotations((0,[0,0,0]),(1.3,[18,0,0]),(1.8,[30,0,0]),(3.3,[30,0,0]),(4.2,[0,0,0])),
            'left_arm':rotations((0,[0,0,0]),(1.3,[10,-16,-25]),(3.2,[10,-16,-25]),(4.2,[0,0,0])),
            'right_arm':rotations((0,[0,0,0]),(1.3,[10,16,25]),(3.2,[10,16,25]),(4.2,[0,0,0])),
        })
        # Pulses in the jaw suggest a pressurised, viscous stream. The mouth's
        # head frame stays fixed so the locked aiming ray remains accurate.
        breath=animation('breath',5,False,{
            'jaw':rotations((0,[0,0,0]),(1,[10,0,0]),(1.9,[28,0,0]),(2,[34,0,0]),(2.3,[30,0,0]),(2.6,[34,0,0]),(2.9,[30,0,0]),(3.2,[34,0,0]),(3.5,[30,0,0]),(3.8,[34,0,0]),(4,[30,0,0]),(5,[0,0,0])),
            'left_arm':rotations((0,[0,0,0]),(1.7,[18,-12,-22]),(2,[-22,10,-12]),(4,[-22,10,-12]),(5,[0,0,0])),
            'right_arm':rotations((0,[0,0,0]),(1.7,[18,12,22]),(2,[-22,-10,12]),(4,[-22,-10,12]),(5,[0,0,0])),
            'left_forearm':rotations((0,[0,0,0]),(1.7,[-20,0,0]),(2,[-5,0,0]),(4,[-5,0,0]),(5,[0,0,0])),
            'right_forearm':rotations((0,[0,0,0]),(1.7,[-20,0,0]),(2,[-5,0,0]),(4,[-5,0,0]),(5,[0,0,0])),
        })
        clips=[idle,walk,melee,slam,volley,breath]
        # In this Y-up rig a negative X jaw rotation lowers its forward rim.
        for clip in clips:
            for frame in clip['bones'].get('jaw',[]):
                if 'rotation' in frame:frame['rotation'][0] *= -1
        return clips


def result(mcp,code):
    payload=mcp.call('risky_eval',code=code)
    return json.loads(next(x['text'] for x in payload if x['type']=='text'))


def build(editor=True):
    model=Maw();model.assemble();skin,glow=model.textures();clips=model.animations()
    write(ASSETS/f'textures/entity/{NAME}.png',png_data(skin))
    write(ASSETS/f'textures/entity/{NAME}_glow.png',png_data(glow))
    data={'texture_width':RESOLUTION,'texture_height':RESOLUTION,'bones':model.bones,'animations':clips}
    write(ASSETS/f'models/entity/{NAME}.json',json.dumps(data,separators=(',',':')))
    if not editor:return model
    mcp=Mcp();mcp.call('create_project',name=NAME,format='bedrock')
    native=[]
    for bone in model.bones:
        b=bone.copy()
        if 'rotation' in b:
            x,y,z=b['rotation'];b['rotation']=[-x,y,-z]
        native.append(b)
    script="""(() => {
      Undo.initEdit({elements:[],outliner:true,textures:[],animations:[]});
      const groups=new Map(),project=Project;
      for(const b of BONES){
        const p=b.pivot,r=b.rotation||[0,0,0];
        const g=new Group({name:b.name,origin:[-p[0],p[1],p[2]],rotation:[-r[0],r[1],r[2]]});
        g.addTo(b.parent?groups.get(b.parent):null).init();groups.set(b.name,g);
        for(const c of b.cubes||[]){const o=c.origin,s=c.size;
          new Cube({name:b.name,from:[-o[0]-s[0],o[1],o[2]],to:[-o[0],o[1]+s[1],o[2]+s[2]],origin:g.origin,box_uv:true,uv_offset:c.uv,autouv:0}).addTo(g).init();}
      }
      project.select();Project.texture_width=512;Project.texture_height=512;
      const tex=new Texture({name:'plaguechanged_maw',folder:'entity',namespace:'gct_additions'}).fromDataURL('data:image/png;base64,'+require('fs').readFileSync(SKIN).toString('base64')).add(false);
      Cube.all.forEach(c=>Object.values(c.faces).forEach(f=>f.texture=tex.uuid));
      for(const clip of CLIPS){const a=new Animation({name:clip.name,length:clip.animation_length,loop:clip.loop?'loop':'once'}).add();
        for(const [name,frames] of Object.entries(clip.bones)){const g=groups.get(name);if(!g)throw Error('Missing Maw bone '+name);const animator=a.getBoneAnimator(g);
          for(const frame of frames){const channel=['rotation','position','scale'].find(c=>frame[c]);const p=frame[channel];animator.addKeyframe({channel,time:frame.time,interpolation:'linear',data_points:[{x:p[0],y:p[1],z:p[2]}]});}}
      }
      Canvas.updateAll();Undo.finishEdit('Build Plaguechanged Maw and six animated behaviours');
      return {bones:Group.all.length,cubes:Cube.all.length,animations:Animation.all.map(a=>a.name)};
    })()""".replace('BONES',json.dumps(native)).replace('SKIN',json.dumps(str(ASSETS/f'textures/entity/{NAME}.png'))).replace('CLIPS',json.dumps([editor_clip(c) for c in clips]))
    print(result(mcp,script))
    write(PROJECT,result(mcp,'({content:Codecs.project.compile()})')['content'])
    result(mcp,'(() => {Project.save_path='+json.dumps(str(PROJECT))+';Project.saved=true;return true;})()')
    print(f'Saved {PROJECT}; {len(model.bones)} bones, {len(model.boxes)} cubes, {len(clips)} animations')
    return model


def previews():
    mcp=Mcp();viewname='maw_export'
    mcp.call('create_offscreen_view',id=viewname,width=900,height=900,antialias=False)
    view="Preview.all.find(p=>p.id==='mcp_offscreen_maw_export')"
    def capture(clip,time,camera,size=900):
        code="""(() => {Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name===CLIP);a.select();a.playing=true;Timeline.setTime(TIME);Animator.preview();
        const v=VIEW;v.camera.position.set(...CAM);v.controls.target.set(0,42,0);v.camPers.fov=36;v.camPers.updateProjectionMatrix();return true;})()""".replace('CLIP',json.dumps(clip)).replace('TIME',str(time)).replace('VIEW',view).replace('CAM',json.dumps(camera))
        result(mcp,code)
        data=result(mcp,'new Promise(resolve=>Screencam.screenshotPreview('+view+',{width:'+str(size)+',height:'+str(size)+'},url=>resolve({image:url})))')
        return Image.open(io.BytesIO(base64.b64decode(data['image'].split(',')[1]))).convert('RGBA')
    try:
        poses=[('front','idle',0,[100,77,-175],'闲置 · 正面'),('back','idle',0,[100,77,175],'闲置 · 背面'),
               ('melee','melee',.5,[100,77,-175],'近战挥爪'),('slam','slam',1.35,[100,77,-175],'重砸蓄力'),
               ('volley','volley',2.3,[100,77,-175],'仰天抛射'),('breath','breath',2.8,[100,77,-175],'蓝焰口水吐息')]
        contact=Image.new('RGB',(1200,1890),(15,21,33));draw=ImageDraw.Draw(contact)
        font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',24)
        for i,(name,clip,time,camera,label) in enumerate(poses):
            picture=capture(clip,time,camera);write(PREVIEWS/f'{name}.png',png_data(picture))
            canvas=Image.new('RGBA',picture.size,(15,21,33,255));canvas.alpha_composite(picture)
            x,y=(i%2)*600+5,(i//2)*630
            contact.paste(canvas.convert('RGB').resize((590,590),Image.Resampling.NEAREST),(x,y))
            draw.text((x+24,y+590),label,font=font,fill=(164,220,244))
        PREVIEWS.mkdir(parents=True,exist_ok=True);contact.save(PREVIEWS/'plaguechanged_maw_preview.png')
        frames=[]
        for index in range(26):
            picture=capture('slam',index/10,[100,77,-175],600)
            canvas=Image.new('RGBA',picture.size,(15,21,33,255));canvas.alpha_composite(picture);frames.append(canvas.convert('RGB'))
        frames[0].save(PREVIEWS/'plaguechanged_maw_slam.gif',save_all=True,append_images=frames[1:],duration=100,loop=0,disposal=2)
        result(mcp,"(() => {Animation.all.forEach(a=>a.playing=false);const a=Animation.all.find(a=>a.name==='idle');a.select();a.playing=true;Timeline.setTime(0);Animator.preview();const v=Preview.selected;v.camera.position.set(100,77,-175);v.controls.target.set(0,42,0);v.camPers.fov=36;v.camPers.updateProjectionMatrix();resizeWindow();return true;})()")
        write(PROJECT,result(mcp,'({content:Codecs.project.compile()})')['content'])
        result(mcp,'(() => {Project.saved=true;return true;})()')
    finally:
        try:mcp.call('delete_offscreen_view',view=viewname)
        except RuntimeError as error:
            if 'onContextMenu is not defined' not in str(error):raise
            result(mcp,'(() => {const v='+view+';if(v){v.renderer.dispose();v.canvas.remove();Preview.all.remove(v);}return true;})()')


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--assets-only',action='store_true');parser.add_argument('--previews-only',action='store_true')
    args=parser.parse_args()
    if args.previews_only:previews()
    else:
        build(not args.assets_only)
        if not args.assets_only:previews()
