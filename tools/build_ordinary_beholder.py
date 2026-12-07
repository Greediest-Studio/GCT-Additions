"""Build an original rusty brown Beholder through Blockbench MCP and paint its pixels."""
from math import cos, hypot, pi, sin
from pathlib import Path
from random import Random
import argparse
import base64
import json

from PIL import Image

from build_beholders import Beholder, export, png_data
from build_starland_mobs import Mcp, write

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
PALETTES = {
    'hide': ((35,17,17),(63,29,23),(90,40,27),(121,59,33),(155,84,46)),
    'ridge': ((41,19,18),(76,32,23),(110,47,29),(148,74,39),(180,107,59)),
    'stalk': ((29,17,19),(56,27,24),(84,38,28),(116,54,34),(148,76,43)),
    'lid': ((43,19,17),(79,32,22),(113,47,26),(151,72,35),(188,104,51)),
    'gum': ((41,11,17),(70,19,21),(108,30,24),(148,49,30),(184,75,40)),
    'mouth': ((10,5,10),(20,8,13),(36,12,17),(58,20,22),(88,31,25)),
    'fang': ((75,48,32),(133,100,62),(185,154,101),(220,199,149),(244,230,185)),
    'spike': ((25,17,19),(43,25,24),(64,34,29),(94,48,34),(124,66,43)),
}


class OrdinaryBeholder(Beholder):
    def __init__(self):
        super().__init__('beholder', False)

    def assemble(self):
        head = self.bone('body', (0,26,0), None)
        # Separate stepped hull segments form a round head, with a deep tooth-lined front.
        for origin,size,style in [
            ((-9,15,3),(18,21,10),'hide'), ((-12,18,-6),(24,17,17),'hide'),
            ((-10,13,-6),(20,7,16),'hide'), ((-10,34,-5),(20,6,15),'ridge'),
            ((-7,38,-3),(14,4,10),'hide'), ((-11,23,-10),(22,12,8),'ridge'),
            ((-8,11,-3),(16,6,12),'hide'), ((-9,23,-13),(18,12,5),'lid'),
        ]: self.box(head,origin,size,style)
        self.box(head,(-7,25.5,-15),(14,9,4),'eye')
        self.eyelids(head,0,25.5,-15,14,9)
        # A sunken mouth behind the raised gums, with offset rows of uneven teeth.
        self.box(head,(-9,11,-12),(18,12,4),'mouth')
        self.box(head,(-10,20,-15),(20,3,5),'gum')
        self.box(head,(-11,12,-14),(3,10,5),'gum')
        self.box(head,(8,12,-14),(3,10,5),'gum')
        jaw=self.bone('jaw',(0,11,-3))
        self.box(jaw,(-10,8,-15),(20,4,11),'gum')
        self.box(jaw,(-8,6,-12),(16,4,11),'hide')
        self.box(jaw,(-6,10,-12),(12,2,4),'mouth')
        for index,x in enumerate((-7,-4,-1,2,5,8)):
            length=5 if index in (0,5) else 3+index%2
            tooth=self.bone(f'upper_fang_{index}',(x,21,-14),rotation=(8,0,-x*1.4))
            self.box(tooth,(x-1,21-length,-15),(2,length,2),'fang')
            self.box(tooth,(x-.5,20-length,-15.2),(1,2,1),'fang')
            tooth=self.bone(f'lower_fang_{index}',(x-1,11,-14),'jaw',(-8,0,x*1.5))
            length=4 if index in(0,5) else 2+index%2
            self.box(tooth,(x-2,11,-15),(2,length,2),'fang')
            self.box(tooth,(x-1.5,11+length,-15),(1,1,1),'fang')
        for side in(-1,1):
            brow=self.bone('brow_left' if side<0 else 'brow_right',(side*4,35,-13),rotation=(0,0,side*9))
            self.box(brow,(side*4-4,34,-14),(8,3,4),'ridge')
        # Ten slender, differently curved stalks: the reference's recognizable crown.
        curves=[
            [(-8,36,-1),(-12,42,-1),(-16,47,-2),(-19,50,-3)],
            [(-4,39,3),(-8,45,3),(-7,51,1),(-10,56,-1)],
            [(1,40,4),(0,46,5),(-1,52,3),(1,58,1)],
            [(6,39,3),(9,45,2),(13,51,1),(15,55,-2)],
            [(10,35,0),(16,39,1),(20,44,-1),(24,45,-3)],
            [(-11,29,2),(-17,33,3),(-23,36,2),(-26,35,-1)],
            [(11,28,4),(18,30,7),(23,33,5),(26,32,0)],
            [(-8,24,10),(-14,22,12),(-19,24,10),(-23,27,5)],
            [(7,24,11),(12,20,12),(18,20,10),(22,24,5)],
            [(-3,37,11),(-5,43,16),(-1,48,16),(5,51,12)],
        ]
        for index,points in enumerate(curves):
            name=f'eyestalk_{index+1:02}'
            stalk=self.bone(name,points[0]);self.stalks.append(name)
            for part,(a,b) in enumerate(zip(points,points[1:])):
                self.segment(stalk,f'{name}_link_{part}',a,b,3 if part==0 else 2,'stalk')
            x,y,z=points[-1]
            eye=self.bone(name+'_eye',(x,y,z),name,(0,12 if x>0 else -12,8 if x>0 else -8))
            self.box(eye,(x-2.5,y-2.5,z-2),(5,5,4),'lid')
            self.box(eye,(x-1.5,y-1.5,z-3),(3,3,2),'small_eye')
            self.eyelids(eye,x,y-1.5,z-3,3,3)
        # Ragged side thorns and hanging tendrils replace the blue variant's flames.
        for index,(a,b) in enumerate([
            ((-10,33,5),(-17,37,8)),((10,33,6),(17,37,10)),
            ((-11,24,7),(-17,21,9)),((11,24,8),(16,19,12)),
            ((-6,39,7),(-8,45,11)),((7,38,7),(12,42,13)),
        ]): self.segment(head,f'thorn_{index}',a,b,2,'spike')
        for i,(x,z,dx,dz) in enumerate([(-7,2,-3,1),(-3,5,-2,2),(1,7,0,3),(6,3,3,2),(-8,-3,-3,-1),(7,-1,2,0)]):
            tail=self.bone(f'hanging_tendril_{i}',(x,12,z))
            self.segment(tail,f'hanging_tendril_{i}_base',(x,12,z),(x+dx,6,z+dz),2,'stalk')
            self.segment(tail,f'hanging_tendril_{i}_tip',(x+dx,6,z+dz),(x+dx+1,1+(i%3),z+dz+2),1,'stalk')

    def paint_surface(self,skin,uv,size,style,seed,glow):
        u,v=uv;w,h,d=map(int,size)
        faces=((d,0,w,d,7),(d+w,0,w,d,-9),(0,d,d,h,-10),(d,d,w,h,0),(d+w,d,d,h,-6),(2*d+w,d,w,h,-8))
        is_lid=style in('upper_lid','lower_lid')
        palette=PALETTES['lid' if is_lid else style] if style not in('eye','small_eye') else None
        for face,(fx,fy,fw,fh,shade) in enumerate(faces):
            rng=Random(seed*131+face*19)
            for yy in range(fh):
                for xx in range(fw):
                    emit=None
                    if style in('eye','small_eye') and face==3:
                        px=(2*xx+1-fw)/fw;py=(2*yy+1-fh)/fh;edge=hypot(px,py)
                        iris=hypot((xx-(fw-1)*.5)/fh,(yy-(fh-1)*.5)/fh)
                        if edge>.99: color=(65,29,19)
                        elif edge>.79: color=(175,102,39)
                        elif iris<.12 or abs(px)<.115 and abs(py)<.43: color=(16,8,11)
                        elif iris<.39:
                            color=(255,168+int(20*sin(xx*2+yy)),38)
                            emit=(255,141,25)
                            if xx==max(0,fw//2-2) and yy==max(0,fh//2-1):color=(255,246,181);emit=color
                        else:color=(244,205,113) if py<0 else (204,143,61)
                    elif style in('eye','small_eye'):
                        color=(127,68,30)
                    else:
                        if style in('hide','ridge'):
                            row=(yy+seed)//3;line=(xx+row*2+seed)%6
                            tone=0 if (yy+abs(line-3)//2+seed)%4==3 else 3 if line==3 else 2
                        elif style=='stalk':tone=3 if(xx+yy//3+seed)%4==0 else 0 if xx==0 else 2
                        elif style=='mouth':tone=1 if yy>fh*.7 else 0
                        elif style=='fang':tone=4 if xx==0 else 2+((yy+seed)%4==0)
                        elif style=='gum':tone=3 if yy==0 else 1+(xx*2+yy+seed)%3
                        else:tone=3 if yy==0 else 1+(xx+yy+seed)%2
                        if is_lid and face==3:
                            seam=fh-1 if style=='upper_lid' else 0
                            tone=0 if yy==seam else 2+(xx//3+yy//2)%2
                        base=palette[min(4,tone)]
                        jitter=shade+rng.choice((-3,-1,0,0,1,3));color=tuple(max(0,min(255,c+jitter)) for c in base)
                    pixel=(u+fx+xx,v+fy+yy);skin.putpixel(pixel,(*color,255))
                    if emit is not None:glow.putpixel(pixel,(*emit,255))

    def animations(self):
        def frames(channel,poses):return [{'time':t,channel:value} for t,value in poses]
        hover={'body':frames('position',[(0,[0,0,0]),(1,[0,1.5,0]),(2,[0,0,0]),(3,[0,-1.5,0]),(4,[0,0,0])]),
               'jaw':frames('rotation',[(0,[0,0,0]),(1,[4,0,0]),(2,[0,0,0]),(3,[-2,0,0]),(4,[0,0,0])])}
        for i,name in enumerate(self.stalks):
            sign=1 if i%2 else -1
            hover[name]=frames('rotation',[(t,[sin(t*pi/2+i)*4,cos(t*pi/2+i)*3,sin(t*pi/2+i)*5*sign]) for t in range(5)])
        for i in range(6):hover[f'hanging_tendril_{i}']=frames('rotation',[(t,[sin(t*pi/2+i)*7,0,cos(t*pi/2+i)*5])for t in range(5)])
        for pair in self.blinking_eyes:
            for name in pair:hover[name]=frames('scale',[(0,[1,0,1]),(4,[1,0,1])])
        blinks={}
        for i,pair in enumerate(self.blinking_eyes):
            time=1.2+(i*.43)%4
            track=[(0,0),(time-.1,0),(time,1),(time+.08,1),(time+.25,0),(8,0)]
            for name in pair:blinks[name]=frames('scale',[(t,[1,s,1])for t,s in track])
        beam={'body':frames('rotation',[(0,[0,0,0]),(.12,[-5,0,0]),(.25,[4,0,0]),(.5,[0,0,0])]),
              'jaw':frames('rotation',[(0,[0,0,0]),(.16,[-13,0,0]),(.3,[-8,0,0]),(.5,[0,0,0])])}
        for i,name in enumerate(self.stalks):
            side=1 if i%2 else -1
            beam[name]=frames('rotation',[(0,[0,0,0]),(.15,[-6,0,side*9]),(.33,[-3,0,side*5]),(.5,[0,0,0])])
        for pair in self.blinking_eyes:
            for name in pair:beam[name]=frames('scale',[(0,[1,0,1]),(.5,[1,0,1])])
        return [{'name':'hover','animation_length':4,'loop':True,'bones':hover},
                {'name':'idle_blink','animation_length':8,'loop':True,'bones':blinks},
                {'name':'mind_beam','animation_length':.5,'loop':False,'bones':beam}]


def validate(model):
    names=set()
    for bone in model.bones:
        assert bone['name'] not in names
        if 'parent' in bone:assert bone['parent'] in names
        names.add(bone['name'])
        for box in bone.get('cubes',[]):
            w,h,d=box['size'];u,v=box['uv']
            assert u>=0 and v>=0 and u+2*(w+d)<=256 and v+h+d<=256
    for clip in model.animations():
        for bone,frames in clip['bones'].items():
            assert bone in names
            assert [f['time'] for f in frames]==sorted(f['time']for f in frames)
    assert len(model.stalks)==10 and len(model.blinking_eyes)==11


def main():
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--assets-only',action='store_true');args=parser.parse_args()
    model=OrdinaryBeholder()
    if args.assets_only:
        model.assemble();skin,glow=model.textures();validate(model)
        write(ASSETS/'textures/entity/beholder.png',png_data(skin));write(ASSETS/'textures/entity/beholder_glow.png',png_data(glow))
        write(ASSETS/'models/entity/beholder.json',json.dumps({'bones':model.bones,'animations':model.animations()},separators=(',',':')))
    else:
        mcp=Mcp();export(mcp,model,preview_camera=(29,93));validate(model)
        view='ordinary_beholder_preview'
        try:mcp.call('create_offscreen_view',id=view,width=768,height=768,antialias=False,copy_view='none')
        except RuntimeError:mcp.call('resize_offscreen_view',view=view,width=768,height=768)
        mcp.call('set_camera_angle',view=view,position=[30,38,-102],target=[0,29,0],projection='perspective',fov=42)
        previews=ROOT/'build/beholder-previews';previews.mkdir(parents=True,exist_ok=True)
        for clip,length,count in [('hover',4,32),('idle_blink',8,40),('mind_beam',.5,12)]:
            pictures=[]
            for frame in range(count):
                mcp.call('animation_timeline',animation_id='animation.'+clip,action='set_time',time=length*frame/count)
                result=mcp.call('capture_screenshot',view=view,max_size=768)
                data=base64.b64decode(next(item for item in result if item['type']=='image')['data'])
                from io import BytesIO
                pictures.append(Image.open(BytesIO(data)).convert('RGBA'))
                if frame==0 and clip=='hover':
                    write(previews/'beholder.png',data);write(previews/'beholder_open.png',data)
            pictures[0].save(previews/('beholder_'+clip+'.gif'),save_all=True,append_images=pictures[1:],duration=round(length*1000/count),loop=0,disposal=2)
        mcp.call('animation_timeline',animation_id='animation.hover',action='set_time',time=0)
        project=json.loads(mcp.call('export_model',codec_id='project',max_content_length=2000000)[0]['text'])['content']
        write(ROOT/'tools/beholder_models/beholder.bbmodel',project)
    print('Ordinary beholder verified:',len(model.bones),'bones,',len(model.boxes),'cubes, 10 stalk eyes, 11 blinking eyes, no flames.')


if __name__=='__main__':main()
