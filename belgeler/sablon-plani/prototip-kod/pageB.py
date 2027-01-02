import sys; sys.path.insert(0,'/tmp/claude-0/comic')
from compose import *
# Manga: sağdan sola okunur, gri ton + ekran tonu
pg=Page(paper=(255,255,255)); M=44; G=True
pg.panel([(M,M),(1200-M,M),(1200-M,500),(M,470)],[
    L_bg('ucurum_kale_m',zoom=1.1,oy=0.3),
    L_tone(alpha=60,step=8,region=0.45)],gray=G)
pg.caption((1200-M-300,M+20,1200-M-20,M+110),'Batı kalesi.\nŞafak vakti.',font='special_elite',size=26,fill=(255,255,255))
y0,y1=494,1000
# sağdaki panel önce okunur
pg.panel([(640,y0+6),(1200-M,y0+30),(1200-M,y1),(610,y1)],[
    L_grad((235,235,235),(140,140,140)),
    L_focus((290,290),inner=0.32,n=160,color=(0,0,0),alpha=230,width=2.5,seed=4),
    L_img(ch('samuray_kenji','ifade_01'),430,(300,506))],gray=G)
pg.balloon((880,y0+54,1140,y0+200),(1000,y0+236),'Demek sonunda\ngeldin, Lale.',"comic_relief_bold",kind='thought',size=24)
pg.panel([(M,y0+2),(616,y0+6),(586,y1),(M,y1)],[
    L_bg('orman_harabe_m',zoom=1.5,ox=0.3,oy=0.5,blur=2),
    L_tone(alpha=80,step=7),
    L_img(ch('kilicci_lale','ifade_01'),440,(300,530))],gray=G)
pg.balloon((M+26,y0+10,M+300,y0+150),(M+200,y0+215),'Sözümü\ntutmaya geldim.',"comic_relief_bold",size=24)
# alt: çapraz bölünmüş düello
y2=1024
pg.panel([(620,y2),(1200-M,y2),(1200-M,1380),(560,1440)],[
    L_grad((250,250,250),(200,200,200)),
    L_speed(angle=20,n=120,color=(0,0,0),alpha=200,seed=7),
    L_img(ch('samuray_kenji','aksiyon_01'),400,(300,420),flip=True)],gray=G)
pg.panel([(M,y2),(596,y2),(536,1440),(M,1440)],[
    L_grad((250,250,250),(200,200,200)),
    L_speed(angle=-20,n=120,color=(0,0,0),alpha=200,seed=8),
    L_img(ch('kilicci_lale','aksiyon_01'),400,(300,420))],gray=G)
pg.panel([(M,1464),(1200-M,1404),(1200-M,1800-M),(M,1800-M)],[
    L_grad((20,20,20),(60,60,60)),
    L_focus((556,160),inner=0.08,n=220,color=(255,255,255),alpha=235,width=3,seed=9),
    L_fx('fx_c2_08',260,(556,170),alpha=1.0)],gray=G)
pg.sfx((600,1610),'KLANG!!',160,(255,255,255),angle=-6,shadow=(90,90,90))
pg.sfx((980,1130),'VUUŞ',90,(255,255,255),angle=-18,font='luckiest_guy',stroke=7,shadow=(120,120,120))
pg.save('/tmp/claude-0/proto/manga-kilic-duellosu.jpg')
