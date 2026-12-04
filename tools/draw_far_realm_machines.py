"""Paint original Minecraft-sized machine pixels and build their block/item models.

All assets are deterministic. No textures or geometry are copied from other mods.
Run with Python and Pillow; previews rasterize the actual exported cuboids.
"""
from pathlib import Path
from random import Random
import json
import math
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/gct_additions'
TEXTURES = ASSETS / 'textures/blocks'
PREVIEWS = ROOT / 'build/far-realm-machine-previews'
MOD = 'gct_additions:blocks/'
COLORS = {
    'stone': [(29,34,40),(36,43,49),(44,52,57),(54,63,66),(66,76,76)],
    'metal': [(27,30,39),(43,47,58),(68,74,84),(98,108,113),(148,163,159)],
    'crystal': [(25,43,49),(44,65,68),(69,93,91),(112,137,123),(161,186,158)],
}


def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')


def pixels(name, palette, seed, size=16):
    rng=Random(seed)
    im=Image.new('RGBA',(size,size))
    for y in range(size):
        for x in range(size):
            color=palette[max(0,min(len(palette)-1,2+rng.choice([-2,-1,0,0,0,1,1,2])))]
            im.putpixel((x,y),color+(255,))
    return im


def edge(draw, size, hi=(132,145,143), lo=(24,28,36)):
    draw.line([(0,size-1),(0,0),(size-1,0)],fill=hi,width=1)
    draw.line([(size-1,0),(size-1,size-1),(0,size-1)],fill=lo,width=1)


def line_glow(draw, points, bright=(239,93,111), dark=(82,26,49)):
    draw.line(points,fill=dark,width=3)
    draw.line(points,fill=bright,width=1)


def texture_set():
    out={}
    stone=pixels('stone',COLORS['stone'],9401)
    d=ImageDraw.Draw(stone)
    for y in [5,11]:
        d.line([(0,y),(15,y)],fill=(24,29,35))
        d.line([(0,y+1),(15,y+1)],fill=(63,73,74))
    for x,y in [(4,0),(10,6),(6,12)]:
        d.line([(x,y),(x,y+4)],fill=(25,32,36))
    out['far_realm_machine_stone']=stone
    trim=pixels('trim',COLORS['metal'],9402)
    d=ImageDraw.Draw(trim);edge(d,16)
    d.rectangle((1,2,14,3),fill=(84,100,104));d.line((1,12,14,12),fill=(20,24,31))
    d.line((1,13,14,13),fill=(106,118,117))
    for x in [2,13]:
        for y in [1,10]:d.point((x,y),fill=(187,197,176))
    out['far_realm_machine_trim']=trim
    for kind,seed in [('extractor',9403),('converter',9404)]:
        side=pixels(kind,COLORS['stone'],seed)
        d=ImageDraw.Draw(side);edge(d,16,(103,119,114))
        d.rectangle((2,2,13,13),outline=(26,32,40))
        d.line((3,3,12,3),fill=(79,96,93))
        if kind=='extractor':
            d.rectangle((5,5,10,11),fill=(20,27,36),outline=(111,125,120))
            line_glow(d,[(7,5),(7,7),(8,8),(8,11)],(222,77,98))
            d.point((8,6),fill=(255,173,164));d.point((9,10),fill=(255,143,146))
            for x in [2,13]:
                d.line((x,7,x,10),fill=(134,145,135));d.point((x,6),fill=(181,188,166))
        else:
            line_glow(d,[(3,9),(5,9),(5,6),(7,6),(8,8),(10,8),(10,11),(12,11)],(220,77,112))
            d.point((7,5),fill=(255,154,175));d.point((11,9),fill=(252,135,156))
        out['far_realm_'+kind+'_side']=side
    crystal=pixels('crystal',COLORS['crystal'],9405)
    d=ImageDraw.Draw(crystal)
    d.polygon([(1,0),(6,0),(4,15),(0,15)],fill=(35,58,62))
    d.polygon([(9,0),(12,0),(15,15),(11,15)],fill=(129,155,133))
    d.line([(6,0),(4,7),(3,15)],fill=(186,207,174))
    line_glow(d,[(8,15),(8,12),(6,10),(7,7),(10,6),(9,3),(10,0)],(96,213,246),(16,74,115))
    d.line([(7,7),(4,6),(3,3)],fill=(38,147,198))
    for p in [(9,12),(6,9),(9,6),(10,2)]:d.point(p,fill=(210,253,255))
    out['far_realm_extractor_crystal']=crystal
    top=pixels('clamp',COLORS['metal'],9406)
    d=ImageDraw.Draw(top);edge(d,16)
    d.rectangle((2,2,13,13),outline=(103,126,122))
    d.rectangle((5,5,10,10),fill=(19,32,40),outline=(151,170,148))
    for p in [(7,1),(14,7),(8,14),(1,8)]:
        d.point(p,fill=(230,81,112));d.point((p[0],min(15,p[1]+1)),fill=(103,37,62))
    out['far_realm_extractor_top']=top
    top=pixels('altar',COLORS['stone'],9407,32)
    d=ImageDraw.Draw(top);edge(d,32,(115,134,126),(17,24,33))
    d.rectangle((2,2,29,29),outline=(105,123,114));d.rectangle((4,4,27,27),outline=(23,29,37))
    for y in range(5,27):
        for x in range(5,27):
            radius=math.hypot(x-15.5,y-15.5)
            if 9.0<radius<10.2:top.putpixel((x,y),(138,54,81,255))
            elif 8.4<radius<9.0:top.putpixel((x,y),(239,99,135,255))
    d.line([(15,7),(15,12),(11,16),(15,20),(15,25)],fill=(246,125,157))
    d.line([(8,16),(12,16),(16,12),(20,16),(24,16)],fill=(240,102,144))
    d.rectangle((14,14,17,17),fill=(17,31,43),outline=(103,189,209))
    for x,y in [(3,3),(26,3),(3,26),(26,26)]:
        d.line([(x,y+2),(x,y),(x+2,y)],fill=(174,193,166))
        d.point((x+1,y+1),fill=(91,188,204))
    out['far_realm_converter_top']=top
    for name,image in out.items():image.save(TEXTURES/(name+'.png'))
    return out


def box(low, high, side='stone', up=None, down=None, rotation=None):
    faces={name:{'texture':'#'+side} for name in ['north','south','east','west']}
    faces['up']={'texture':'#'+(up or side)}
    faces['down']={'texture':'#'+(down or side)}
    result={'from':list(low),'to':list(high),'faces':faces}
    if rotation is not None:result['rotation']=rotation
    return result


def models():
    tex={'stone':MOD+'far_realm_machine_stone','trim':MOD+'far_realm_machine_trim',
         'side':MOD+'far_realm_extractor_side','top':MOD+'far_realm_extractor_top',
         'crystal':MOD+'far_realm_extractor_crystal','particle':MOD+'far_realm_machine_stone'}
    extractor=[box((1,0,1),(15,3,15),'stone','trim'),box((2,3,2),(14,4,14),'trim'),
               box((4,4,4),(12,9,12),'side','top'),box((3,9,3),(13,11,13),'trim','top')]
    for x,z in [(3,3),(11,3),(3,11),(11,11)]:
        extractor.append(box((x,6,z),(x+2,12,z+2),'trim'))
    for low,high in [((5,10,5),(11,12,11)),((6,12,6),(10,14,10)),((7,14,7),(9,16,9)),
                     ((7.5,16,7.5),(8.5,19,8.5))]:
        extractor.append(box(low,high,'crystal',rotation={'origin':[8,10,8],'axis':'y','angle':22.5,'rescale':False}))
    converter=[box((1,0,1),(15,3,15),'stone','trim'),box((2,3,2),(14,4,14),'trim'),
               box((5,4,5),(11,10,11),'side','trim'),box((1,10,1),(15,12,15),'trim','top'),
               box((2,12,2),(14,13,14),'trim','top')]
    for x,z in [(1,1),(13,1),(1,13),(13,13)]:
        converter.append(box((x,11,z),(x+2,14,z+2),'trim','crystal'))
    for name,elements,textures in [('far_realm_energy_extractor',extractor,tex),('far_realm_converter',converter,
            dict(tex,side=MOD+'far_realm_converter_side',top=MOD+'far_realm_converter_top'))]:
        model={'parent':'block/block','ambientocclusion':True,'textures':textures,'elements':elements}
        write(ASSETS/'models/block'/(name+'.json'),model)
        write(ASSETS/'blockstates'/(name+'.json'),{'variants':{'normal':{'model':'gct_additions:'+name}}})
        write(ASSETS/'models/item'/(name+'.json'),{'parent':'gct_additions:block/'+name,
            'display':{'gui':{'rotation':[30,225,0],'translation':[0,0,0],'scale':[.72,.72,.72]},
                       'ground':{'rotation':[0,0,0],'translation':[0,2,0],'scale':[.3,.3,.3]},
                       'fixed':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[.7,.7,.7]}}})


def preview(name,textures):
    """Rasterize the exported model's visible textured faces, including JSON rotations."""
    model=json.loads((ASSETS/'models/block'/(name+'.json')).read_text())
    im=Image.new('RGBA',(520,440),(18,22,30,255))
    faces=[]
    for e in model['elements']:
        x0,y0,z0=e['from'];x1,y1,z1=e['to']
        points={'up':[(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)],
                'east':[(x1,y1,z0),(x1,y0,z0),(x1,y0,z1),(x1,y1,z1)],
                'south':[(x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)]}
        for face,quad in points.items():
            if 'rotation' in e:
                rot=e['rotation'];cx,cy,cz=rot['origin'];a=math.radians(rot['angle'])
                quad=[(cx+(x-cx)*math.cos(a)+(z-cz)*math.sin(a),y,
                       cz-(x-cx)*math.sin(a)+(z-cz)*math.cos(a)) for x,y,z in quad]
            key=e['faces'][face]['texture'][1:]
            texture=textures[model['textures'][key].split('/')[-1]]
            faces.append((sum(x+y*.9+z for x,y,z in quad)/4,quad,texture,{'up':1,'east':.76,'south':.59}[face]))
    def project(p):
        x,y,z=p
        return 260+(x-z)*12, 270+(x+z-16)*5.5-y*12
    for _,quad,texture,shade in sorted(faces,key=lambda f:f[0]):
        projected=[project(p) for p in quad]
        uv=[(0,0),(1,0),(1,1),(0,1)]
        for inds in [(0,1,2),(0,2,3)]:
            a,b,c=[projected[i] for i in inds];ta,tb,tc=[uv[i] for i in inds]
            den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1])
            if abs(den)<1e-8:continue
            for py in range(max(0,int(min(a[1],b[1],c[1]))),min(im.height,int(max(a[1],b[1],c[1]))+1)):
                for px in range(max(0,int(min(a[0],b[0],c[0]))),min(im.width,int(max(a[0],b[0],c[0]))+1)):
                    w0=((b[1]-c[1])*(px+.5-c[0])+(c[0]-b[0])*(py+.5-c[1]))/den
                    w1=((c[1]-a[1])*(px+.5-c[0])+(a[0]-c[0])*(py+.5-c[1]))/den;w2=1-w0-w1
                    if min(w0,w1,w2)<-1e-6:continue
                    u=ta[0]*w0+tb[0]*w1+tc[0]*w2;v=ta[1]*w0+tb[1]*w1+tc[1]*w2
                    col=texture.getpixel((min(texture.width-1,int(u*texture.width)),min(texture.height-1,int(v*texture.height))))
                    im.putpixel((px,py),tuple(int(x*shade) for x in col[:3])+(255,))
    im.save(PREVIEWS/(name+'.png'))


def main():
    TEXTURES.mkdir(parents=True,exist_ok=True);PREVIEWS.mkdir(parents=True,exist_ok=True)
    textures=texture_set();models()
    sheet=Image.new('RGBA',(len(textures)*96,192),(20,25,33,255))
    for index,(name,image) in enumerate(textures.items()):
        sheet.alpha_composite(image.resize((96,96),Image.Resampling.NEAREST),(index*96,24))
    sheet.save(PREVIEWS/'machine-pixels.png')
    preview('far_realm_energy_extractor',textures);preview('far_realm_converter',textures)
    print('Painted',len(textures),'original pixel textures, two block/item models and actual-model previews.')


if __name__=='__main__':main()
