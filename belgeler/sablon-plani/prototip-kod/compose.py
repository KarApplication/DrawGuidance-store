import math, random, sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageOps, ImageEnhance, ImageChops
A='/home/user/drawguidance-store/android/app/src/main/assets/'
def F(name,size): return ImageFont.truetype(A+'fonts/'+name+'.ttf',size)
def bg(n): return Image.open(A+f'comic/backgrounds/bg_{n}.webp').convert('RGBA')
def ch(c,v): return Image.open(A+f'comic/chars/char_{c}_{v}.webp').convert('RGBA')
def fx(n): return Image.open(A+(f'comic/objects/{n}.webp' if n.startswith('it_') else f'comic/effects/{n}.webp')).convert('RGBA')
S=2  # süper örnekleme
W,H=1200*S,1800*S
def s(v): return int(v*S)
def P(pts): return [(s(x),s(y)) for x,y in pts]

class Page:
    def __init__(self, paper=(255,255,255)):
        self.im=Image.new('RGBA',(W,H),paper+(255,)); self.d=ImageDraw.Draw(self.im)
    def panel(self, poly, layers, border=6, gray=False):
        poly=P(poly); xs=[p[0] for p in poly]; ys=[p[1] for p in poly]
        box=(min(xs),min(ys),max(xs),max(ys)); bw,bh=box[2]-box[0],box[3]-box[1]
        canvas=Image.new('RGBA',(bw,bh),(255,255,255,255))
        for L in layers: L(canvas)
        if gray:
            g=ImageOps.grayscale(canvas.convert('RGB')); g=ImageEnhance.Contrast(g).enhance(1.25); canvas=g.convert('RGBA')
        mask=Image.new('L',(W,H),0); ImageDraw.Draw(mask).polygon(poly,fill=255)
        full=Image.new('RGBA',(W,H),(0,0,0,0)); full.paste(canvas,(box[0],box[1]))
        self.im.paste(full,(0,0),mask)
        self.d.line(poly+[poly[0]],fill=(15,15,18,255),width=s(border),joint='curve')
        return box
    # --- sayfa üstü öğeler
    def balloon(self, rect, tail, text, font, kind='speech', pad=18, size=30, fill=(255,255,255), color=(20,20,20), tcol=None):
        x0,y0,x1,y1=[s(v) for v in rect]; cx,cy=(x0+x1)/2,(y0+y1)/2; tx,ty=s(tail[0]),s(tail[1])
        lw=s(3.5)
        if kind=='speech':
            ang=math.atan2(ty-cy,tx-cx); perp=ang+math.pi/2; bw=s(26)
            base=(cx+math.cos(ang)*(x1-x0)*0.3, cy+math.sin(ang)*(y1-y0)*0.3)
            tri=[(base[0]+math.cos(perp)*bw,base[1]+math.sin(perp)*bw),(tx,ty),(base[0]-math.cos(perp)*bw,base[1]-math.sin(perp)*bw)]
            self.d.ellipse((x0,y0,x1,y1),fill=color+(255,))
            self.d.line(tri,fill=color+(255,),width=lw*2,joint='curve')
            self.d.polygon(tri,fill=color+(255,))
            # iç dolgu (çizgi kalınlığı kadar içeride)
            self.d.ellipse((x0+lw,y0+lw,x1-lw,y1-lw),fill=fill+(255,))
            k=lw*1.0
            inner=[(tri[0][0]-math.cos(perp)*k,tri[0][1]-math.sin(perp)*k),(tx-math.cos(ang)*k*2.2,ty-math.sin(ang)*k*2.2),(tri[2][0]+math.cos(perp)*k,tri[2][1]+math.sin(perp)*k)]
            self.d.polygon(inner,fill=fill+(255,))
        elif kind=='thought':
            rx,ry=(x1-x0)/2,(y1-y0)/2
            for k in range(14):
                a=2*math.pi*k/14; r=min(rx,ry)*0.32
                bx,by=cx+math.cos(a)*(rx-r*0.6),cy+math.sin(a)*(ry-r*0.6)
                self.d.ellipse((bx-r,by-r,bx+r,by+r),fill=fill+(255,),outline=color+(255,),width=lw)
            self.d.ellipse((x0+s(18),y0+s(14),x1-s(18),y1-s(14)),fill=fill+(255,))
            for k,rr in enumerate([14,9,6]):
                t=0.35+0.22*k; bx,by=cx+(tx-cx)*t*1.15,cy+(ty-cy)*t*1.15; r=s(rr)
                self.d.ellipse((bx-r,by-r,bx+r,by+r),fill=fill+(255,),outline=color+(255,),width=lw)
        elif kind=='shout':
            rx,ry=(x1-x0)/2,(y1-y0)/2; pts=[]
            n=22
            for k in range(n*2):
                a=math.pi*k/n; r=1.0 if k%2==0 else 0.78
                pts.append((cx+math.cos(a)*rx*r*1.08,cy+math.sin(a)*ry*r*1.12))
            ang=math.atan2(ty-cy,tx-cx); i=int(((ang%(2*math.pi))/(2*math.pi))*n*2)
            pts[i]=(tx,ty)
            self.d.polygon(pts,fill=fill+(255,),outline=color+(255,),width=lw)
        self.text_center((cx,cy),text,font,size,tcol or color,maxw=(x1-x0)*0.78)
    def text_center(self, c, text, font, size, color, maxw=None, stroke=0, stroke_fill=None, spacing=1.15):
        f=F(font,s(size)); lines=text.split('\n')
        hs=[f.getbbox(l)[3]-f.getbbox('Ag')[1] for l in lines]; lh=s(size)*spacing
        y=c[1]-lh*len(lines)/2
        for l in lines:
            w=self.d.textlength(l,font=f)
            self.d.text((c[0]-w/2,y),l,font=f,fill=color+(255,) if len(color)==3 else color,stroke_width=stroke,stroke_fill=stroke_fill)
            y+=lh
    def caption(self, rect, text, font='comic_relief_bold', size=24, fill=(255,236,140), color=(20,20,20)):
        x0,y0,x1,y1=[s(v) for v in rect]
        self.d.rectangle((x0+s(5),y0+s(5),x1+s(5),y1+s(5)),fill=(0,0,0,110))
        self.d.rectangle((x0,y0,x1,y1),fill=fill+(255,),outline=(20,20,20,255),width=s(3))
        self.text_center(((x0+x1)/2,(y0+y1)/2),text,font,size,color)
    def sfx(self, c, text, size, fill, angle=0, font='bangers', stroke=10, shadow=(0,0,0)):
        f=F(font,s(size)); tw=int(self.d.textlength(text,font=f))+s(80); th=s(size*1.6)
        layer=Image.new('RGBA',(tw,th),(0,0,0,0)); ld=ImageDraw.Draw(layer)
        ld.text((s(40)+s(8),s(10)+s(8)),text,font=f,fill=shadow+(255,),stroke_width=s(stroke),stroke_fill=shadow+(255,))
        ld.text((s(40),s(10)),text,font=f,fill=fill+(255,),stroke_width=s(stroke),stroke_fill=(15,15,15,255))
        layer=layer.rotate(angle,expand=True,resample=Image.BICUBIC)
        self.im.alpha_composite(layer,(int(s(c[0])-layer.width/2),int(s(c[1])-layer.height/2)))
    def save(self, path):
        self.im.convert('RGB').resize((1200,1800),Image.LANCZOS).save(path, quality=92)

# --- panel içi katmanlar (tuval koordinatı: panel kutusuna göre, sayfa ölçeğinde px)
def L_bg(name, zoom=1.0, ox=0.5, oy=0.5, dark=1.0, blur=0):
    def f(cv):
        b=bg(name); cw,chh=cv.size; sc=max(cw/b.width,chh/b.height)*zoom
        b=b.resize((int(b.width*sc),int(b.height*sc)),Image.LANCZOS)
        x=int((b.width-cw)*ox); y=int((b.height-chh)*oy); b=b.crop((x,y,x+cw,y+chh))
        if blur: b=b.filter(ImageFilter.GaussianBlur(s(blur)))
        if dark!=1.0: b=ImageEnhance.Brightness(b).enhance(dark)
        cv.alpha_composite(b)
    return f
def L_img(img, h, at, anchor='bottom', flip=False, glow=None):
    def f(cv):
        im=img if not flip else ImageOps.mirror(img)
        sc=s(h)/im.height; im=im.resize((int(im.width*sc),int(im.height*sc)),Image.LANCZOS)
        x=int(s(at[0])-im.width/2); y=int(s(at[1])-(im.height if anchor=='bottom' else im.height/2))
        if glow:
            a=im.split()[3].filter(ImageFilter.GaussianBlur(s(14))); g=Image.new('RGBA',im.size,glow+(0,)); g.putalpha(a.point(lambda v:min(255,int(v*1.4))))
            cv.alpha_composite(g,(x,y)) if x>=0 and y>=0 else None
        tmp=Image.new('RGBA',cv.size,(0,0,0,0)); tmp.paste(im,(x,y),im); cv.alpha_composite(tmp)
    return f
def L_focus(center, inner=0.28, n=120, color=(255,255,255), alpha=200, width=3, seed=1):
    def f(cv):
        rnd=random.Random(seed); d=ImageDraw.Draw(cv,'RGBA'); cw,chh=cv.size; cx,cy=s(center[0]),s(center[1]); R=math.hypot(cw,chh)
        for k in range(n):
            a=rnd.random()*2*math.pi; r0=R*inner*(0.8+rnd.random()*0.5); w=s(width)*(0.5+rnd.random())
            p0=(cx+math.cos(a)*r0,cy+math.sin(a)*r0); p1=(cx+math.cos(a)*R,cy+math.sin(a)*R)
            pe=(cx+math.cos(a+0.012)*R,cy+math.sin(a+0.012)*R)
            d.polygon([p0,p1,pe],fill=color+(alpha,))
    return f
def L_speed(angle=0, n=70, color=(255,255,255), alpha=170, seed=2, band=None):
    def f(cv):
        rnd=random.Random(seed); lay=Image.new('RGBA',cv.size,(0,0,0,0)); d=ImageDraw.Draw(lay); cw,chh=cv.size
        for k in range(n):
            y=rnd.random()*chh; x0=rnd.random()*cw*0.6; ln=cw*(0.3+rnd.random()*0.6)
            if band and band[0]*chh<y<band[1]*chh: continue
            d.line((x0,y,x0+ln,y),fill=color+(alpha,),width=max(1,int(s(1.5)*(0.5+rnd.random()*2))))
        lay=lay.rotate(angle,resample=Image.BICUBIC); cv.alpha_composite(lay)
    return f
def L_tone(alpha=70, step=9, region=None):
    def f(cv):
        cw,chh=cv.size; lay=Image.new('RGBA',cv.size,(0,0,0,0)); d=ImageDraw.Draw(lay); st=s(step)
        for yy in range(0,chh,st):
            for xx in range(0,cw,st):
                off=st/2 if (yy//st)%2 else 0
                t=yy/chh if region is None else max(0,1-yy/(chh*region))
                r=st*0.42*t
                if r>0.6: d.ellipse((xx+off-r,yy-r,xx+off+r,yy+r),fill=(0,0,0,alpha))
        cv.alpha_composite(lay)
    return f
def L_grad(top, bottom, alpha=255):
    def f(cv):
        cw,chh=cv.size; g=Image.new('RGBA',(1,chh))
        for y in range(chh):
            t=y/chh; g.putpixel((0,y),tuple(int(top[i]*(1-t)+bottom[i]*t) for i in range(3))+(alpha,))
        cv.alpha_composite(g.resize((cw,chh)))
    return f
def L_vignette(strength=0.55, color=(0,0,0)):
    def f(cv):
        cw,chh=cv.size; m=Image.new('L',(cw,chh),0); d=ImageDraw.Draw(m)
        d.ellipse((-cw*0.15,-chh*0.15,cw*1.15,chh*1.15),fill=255); m=m.filter(ImageFilter.GaussianBlur(min(cw,chh)*0.18))
        v=Image.new('RGBA',(cw,chh),color+(255,)); v.putalpha(ImageOps.invert(m).point(lambda p:int(p*strength))); cv.alpha_composite(v)
    return f
def L_fx(name, h, at, rot=0, alpha=1.0, flip=False):
    def f(cv):
        im=fx(name)
        if flip: im=ImageOps.mirror(im)
        sc=s(h)/im.height; im=im.resize((int(im.width*sc),int(im.height*sc)),Image.LANCZOS).rotate(rot,expand=True,resample=Image.BICUBIC)
        if alpha<1: im.putalpha(im.split()[3].point(lambda v:int(v*alpha)))
        tmp=Image.new('RGBA',cv.size,(0,0,0,0)); tmp.paste(im,(int(s(at[0])-im.width/2),int(s(at[1])-im.height/2)),im)
        cv.alpha_composite(tmp, ) if False else cv.alpha_composite(ImageChops.add(Image.new('RGBA',cv.size,(0,0,0,0)),tmp))
    return f
