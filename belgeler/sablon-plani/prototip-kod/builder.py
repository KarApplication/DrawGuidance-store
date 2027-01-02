import sys; sys.path.insert(0,'/tmp/claude-0/comic')
from compose import *
M=44; GU=24
def layout(kind):
    X0,X1,Y0,Y1=M,1200-M,M,1800-M
    if kind=='L3':  # geniş üst, iki orta, geniş alt
        a=Y0+470; b=a+GU+470
        return [[(X0,Y0),(X1,Y0),(X1,a),(X0,a)],[(X0,a+GU),(600-GU/2,a+GU),(600-GU/2,b),(X0,b)],[(600+GU/2,a+GU),(X1,a+GU),(X1,b),(600+GU/2,b)],[(X0,b+GU),(X1,b+GU),(X1,Y1),(X0,Y1)]]
    if kind=='L3s':  # eğik orta
        a=Y0+470; b=a+GU+470
        return [[(X0,Y0),(X1,Y0),(X1,a),(X0,a)],[(X0,a+GU),(640,a+GU),(580,b),(X0,b)],[(664,a+GU),(X1,a+GU),(X1,b),(604,b)],[(X0,b+GU+30),(X1,b+GU),(X1,Y1),(X0,Y1)]]
    if kind=='L5':  # üst geniş, orta 3'lü, alt ikili
        a=Y0+520; b=a+GU+420; w=(X1-X0-2*GU)/3
        mid=[[(X0+i*(w+GU),a+GU),(X0+i*(w+GU)+w,a+GU),(X0+i*(w+GU)+w,b),(X0+i*(w+GU),b)] for i in range(3)]
        return [[(X0,Y0),(X1,Y0),(X1,a),(X0,a)]]+mid+[[(X0,b+GU),(700-GU/2,b+GU),(700-GU/2,Y1),(X0,Y1)],[(700+GU/2,b+GU),(X1,b+GU),(X1,Y1),(700+GU/2,Y1)]]
    if kind=='S4':  # dört şerit
        h=(Y1-Y0-3*GU)/4
        return [[(X0,Y0+i*(h+GU)),(X1,Y0+i*(h+GU)),(X1,Y0+i*(h+GU)+h),(X0,Y0+i*(h+GU)+h)] for i in range(4)]
    if kind=='BIG':  # büyük açılış + alt ikili
        a=Y0+1050
        return [[(X0,Y0),(X1,Y0),(X1,a),(X0,a)],[(X0,a+GU),(600-GU/2,a+GU),(600-GU/2,Y1),(X0,Y1)],[(600+GU/2,a+GU),(X1,a+GU),(X1,Y1),(600+GU/2,Y1)]]
    if kind=='WT':  # webtoon: dar, boşluklu dikey akış
        return [[(X0,Y0),(X1,Y0),(X1,Y0+420),(X0,Y0+420)],[(X0+140,Y0+520),(X1,Y0+520),(X1,Y0+900),(X0+140,Y0+900)],[(X0,Y0+1000),(X1-140,Y0+1000),(X1-140,Y0+1330),(X0,Y0+1330)],[(X0,Y0+1420),(X1,Y0+1420),(X1,Y1),(X0,Y1)]]
    if kind=='MG':  # manga: sağdan sola (ilk panel sağ üst)
        a=Y0+560; b=a+GU+500
        return [[(500+GU/2,Y0),(X1,Y0),(X1,a),(500+GU/2,a)],[(X0,Y0),(500-GU/2,Y0),(500-GU/2,a),(X0,a)],[(X0,a+GU),(X1,a+GU),(X1,b),(X0,b)],[(620,b+GU),(X1,b+GU),(X1,Y1),(560,Y1)],[(X0,b+GU),(596,b+GU),(536,Y1),(X0,Y1)]]
def bbox(poly):
    xs=[p[0] for p in poly]; ys=[p[1] for p in poly]; return min(xs),min(ys),max(xs),max(ys)

QA=[]
def _cut(img,hh,at,poly,x0,y0,flip):
    from PIL import ImageDraw as _D
    sc=hh/img.height; w=int(img.width*sc); h=int(hh)
    a=img.split()[3].resize((max(1,w),max(1,h)))
    px=at[0]+x0-w/2; py=at[1]+y0-h   # sayfa koordinatı
    m=Image.new('L',(1200,1800),0); _D.Draw(m).polygon(poly,fill=255)
    tot=0; out={'top':0,'bottom':0,'left':0,'right':0}
    A_=a.load(); M=m.load(); step=3
    for yy in range(0,h,step):
        for xx in range(0,w,step):
            if A_[xx,yy]>128:
                tot+=1; X=int(px+xx); Y=int(py+yy)
                if not(0<=X<1200 and 0<=Y<1800) or M[X,Y]==0:
                    if yy<h*0.15: out['top']+=1
                    elif yy>h*0.85: out['bottom']+=1
                    elif xx<w/2: out['left']+=1
                    else: out['right']+=1
    return {k:round(v/max(tot,1),3) for k,v in out.items()},(px,py,px+w,py+h)
def _ov(a,b):
    ix=max(0,min(a[2],b[2])-max(a[0],b[0])); iy=max(0,min(a[3],b[3])-max(a[1],b[1])); return ix*iy/max(1,(a[2]-a[0])*(a[3]-a[1]))
def build(spec, out):
    pg=Page(paper=spec.get('paper',(250,248,242))); polys=spec.get('polys') or layout(spec['layout']); gray=spec.get('gray',False)
    rep=[]
    if spec.get('title'):
        pass
    for poly,P_ in zip(polys, spec['panels']):
        x0,y0,x1,y1=bbox(poly); w,h=x1-x0,y1-y0; L=[]; heads=[]
        if 'bg' in P_: b=P_['bg']; L.append(L_bg(b[0],**b[1]) if isinstance(b,tuple) else L_bg(b))
        if 'grad' in P_: L.append(L_grad(*P_['grad']))
        if P_.get('tone'): L.append(L_tone(alpha=P_.get('tone_a',60),step=8,region=P_.get('tone_r')))
        if 'speed' in P_: a,c=P_['speed']; L.append(L_speed(angle=a,n=90,color=c,alpha=170))
        if 'focus' in P_: fx_,fy_,c=P_['focus']; L.append(L_focus((w*fx_,h*fy_),inner=0.28,n=150,color=c,alpha=200,width=3))
        for f in P_.get('fx',[]):
            n,hf,xf,yf=f[:4]; rot=f[4] if len(f)>4 else 0; L.append(L_fx(n,h*hf,(w*xf,h*yf),rot=rot))
        for c in P_.get('chars',[]):
            cid,var,hf,xf=c[:4]; flip=c[4] if len(c)>4 else False; yb=c[5] if len(c)>5 else 1.0
            img=ch(cid,var); hh=h*hf
            if img.height/img.width<=1.25 and yb>=0.99: yb=1.0+0.17*hf  # bust: hide cut shoulder corners below panel edge
            L.append(L_img(img,hh,(w*xf,h*yb+4),flip=flip))
            ww=img.width*hh/img.height; heads.append((x0+w*xf, y0+h*yb-hh, ww))
            cut,bb=_cut(img,hh,(w*xf,h*yb+4),poly,x0,y0,flip); tall=img.height/img.width>1.25
            bw_,bh_=bb[2]-bb[0],bb[3]-bb[1]
            face=(bb[0]+bw_*0.3,bb[1]+bh_*0.02,bb[2]-bw_*0.3,bb[1]+bh_*0.17) if tall else (bb[0]+bw_*0.22,bb[1]+bh_*0.18,bb[2]-bw_*0.22,bb[1]+bh_*0.62)
            rep.append(dict(panel=len(P_.get('_dummy',[])) ,pi=spec['panels'].index(P_),c=f'{cid}/{var}',cut=cut,face=face,scale=round(hh/h,2),tall=tall,px=round(hh)))
        if P_.get('vig'): L.append(L_vignette(P_['vig']))
        pg.panel(poly,L,gray=gray or P_.get('gray',False))
        P_['_box']=(x0,y0,w,h); P_['_heads']=heads
    for P_ in spec['panels']:
        x0,y0,w,h=P_['_box']
        for bl in P_.get('balloons',[]):
            text,xf,yf,wf,hf=bl[:5]; kind=bl[5] if len(bl)>5 else 'speech'; who=bl[6] if len(bl)>6 else 0
            r=(x0+w*xf,y0+h*yf,x0+w*(xf+wf),y0+h*(yf+hf))
            if isinstance(who,tuple): t=(x0+w*who[0],y0+h*who[1])
            elif P_['_heads']:
                hx,hy,hw=P_['_heads'][who]; t=(hx+(r[0]+r[2])/2*0.0 + (hw*0.18 if (r[0]+r[2])/2>hx else -hw*0.18), max(r[3]+26, hy+8))
            else: t=((r[0]+r[2])/2,r[3]+40)
            style=spec.get('bfont','comic_relief_bold'); col=(20,20,20)
            if spec.get('starter'): col=(120,120,130)
            P_.setdefault('_ov',[]).append(r); pg.balloon(r,t,text,style,kind=kind,size=bl[7] if len(bl)>7 else 24,color=(20,20,20),tcol=col)
        if 'caption' in P_:
            t,xf,yf,wf=P_['caption'][:4]; hgt=P_['caption'][4] if len(P_['caption'])>4 else 50
            P_.setdefault('_ov',[]).append((x0+w*xf,y0+h*yf,x0+w*(xf+wf),y0+h*yf+hgt))
            pg.caption((x0+w*xf,y0+h*yf,x0+w*(xf+wf),y0+h*yf+hgt),t,font=spec.get('cfont','comic_relief_bold'),size=22,fill=spec.get('cfill',(255,236,140)))
        for s_ in P_.get('sfx',[]):
            t,xf,yf,sz,col,ang=s_[:6]; font=s_[6] if len(s_)>6 else 'bangers'
            P_.setdefault('_ov',[]).append((x0+w*xf-sz*len(t)*0.28,y0+h*yf-sz*0.5,x0+w*xf+sz*len(t)*0.28,y0+h*yf+sz*0.5)); pg.sfx((x0+w*xf,y0+h*yf),t,sz,col,angle=ang,font=font)
        for lab in P_.get('label',[]):
            t,xf,yf=lab; cx,cy=x0+w*xf,y0+h*yf
            f=F('patrick_hand',s(22)); tw=pg.d.textlength(t,font=f)
            pg.d.rounded_rectangle((s(cx)-tw/2-s(12),s(cy)-s(18),s(cx)+tw/2+s(12),s(cy)+s(20)),radius=s(10),fill=(255,255,255,215),outline=(90,110,160,255),width=s(2))
            pg.d.text((s(cx)-tw/2,s(cy)-s(15)),t,font=f,fill=(70,90,140,255))
    allov=[r for P_ in spec['panels'] for r in P_.get('_ov',[])]
    for r in rep:
        fo=max([_ov(r['face'],o) for o in allov]+[0])
        flags=[]
        bad={k:v for k,v in r['cut'].items() if v>0.02 and not (k=='bottom' and not r['tall'])}
        if bad: flags.append('KESIK '+str(bad))
        if fo>0.12: flags.append(f'YUZ KAPALI {fo:.2f}')
        if r['px']>560: flags.append(f'BUYUK {r["px"]}px')
        QA.append((out.split('/')[-1],r['pi'],r['c'],r['scale'],' | '.join(flags)))
    pg.save(out)
