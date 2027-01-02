import sys; sys.path.insert(0,'/tmp/claude-0/comic')
from compose import *
pg=Page(paper=(250,248,242))
M=44
# P1 açılış: şehir
pg.panel([(M,M),(1200-M,M),(1200-M,540),(M,540)],[
    L_bg('neon_cadde',zoom=1.05,oy=0.35),
    L_grad((10,0,40),(10,0,40),alpha=40),
    L_img(ch('ajan_nova','aksiyon_01'),300,(860,488)),
    L_vignette(0.5)])
pg.caption((M+24,M+22,M+560,M+78),'NEO-İSTANBUL, 2087. GECE YARISI.',size=24)
pg.caption((1200-M-360,470,1200-M-24,520),'Ajan Nova göreve hazır.',size=22,fill=(255,255,255))
# P2 hacker (sağ kenarı eğik)
y0,y1=564,1060
b2=pg.panel([(M,y0),(632,y0),(578,y1),(M,y1)],[
    L_bg('neon_ara_sokak',zoom=1.25,ox=0.2,oy=0.6,dark=0.75),
    L_img(ch('hacker_ozan','gunluk_01'),360,(330,496)),
    L_vignette(0.45,(20,0,40))])
pg.balloon((M+22,y0+20,M+372,y0+170),(M+250,y0+205),'Kasa kapısı\n30 saniye açık!\nSonra her yer alarm.',"comic_relief_bold",size=25)
# P3 yakın çekim
pg.panel([(656,y0),(1200-M,y0),(1200-M,y1),(602,y1)],[
    L_bg('neon_cadde',zoom=1.6,ox=0.75,oy=0.4,dark=0.55,blur=3),
    L_focus((300,270),inner=0.3,n=150,color=(120,230,255),alpha=150,width=3),
    L_img(ch('ajan_nova','ifade_02'),420,(290,496))])
pg.balloon((760,y0+22,1130,y0+170),(905,y0+200),'Otuz saniye mi?\nBana fazla bile.',"comic_relief_bold",size=26)
# P4 aksiyon: hız çizgileri, efekt, ses efekti
y2=1084
pg.panel([(M,y2+40),(1200-M,y2),(1200-M,1800-M),(M,1800-M)],[
    L_bg('neon_ara_sokak',zoom=1.1,ox=0.5,oy=0.55,dark=0.45,blur=2),
    L_speed(angle=-4,n=90,color=(150,235,255),alpha=150,band=(0.35,0.62)),
    L_fx('fx_c2_09',330,(760,330),rot=-8,alpha=0.95),
    L_fx('fx_c2_08',200,(980,300),rot=-5),
    L_img(ch('ajan_nova','aksiyon_02'),560,(330,672)),
    L_vignette(0.55)])
pg.sfx((880,1230),'ZAAP!',170,(110,235,255),angle=10)
pg.balloon((1200-M-290,1800-M-200,1200-M-24,1800-M-40),(1200-M+10,1800-M-60),'DUR!\nKIPIRDAMA!',"bangers",kind='shout',size=40)
pg.caption((M+24,y2+70,M+340,y2+120),'Tam 29 saniye sonra...',size=22,fill=(255,255,255))
pg.save('/tmp/claude-0/proto/cr-neon-sehir.jpg')
