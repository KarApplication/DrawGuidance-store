import sys; sys.path.insert(0,'/tmp/claude-0/comic')
from compose import *
# Okul komedisi: 4 yatay şerit, pastel, yumuşak köşeli paneller, ifade ikonları
pg=Page(paper=(255,244,236)); M=44; G=22
pg.text_center((600*S,M*S+26*S),'SINAV PANİĞİ','luckiest_guy',42,(232,86,120),stroke=s(6),stroke_fill=(255,255,255,255))
top=M+70; h=(1800-M-top-3*G)/4
rows=[top+i*(h+G) for i in range(4)]
def R(i,x0=M,x1=1200-M): return [(x0,rows[i]),(x1,rows[i]),(x1,rows[i]+h),(x0,rows[i]+h)]
pg.panel(R(0),[L_bg('sakura_sokak',zoom=1.0,oy=0.55),L_img(ch('ogrenci_ece','poz_02'),360,(300,h+12)),L_img(ch('ogrenci_arda','poz_01'),300,(840,h+12),flip=True)])
pg.balloon((M+380,rows[0]+20,M+700,rows[0]+150),(M+310,rows[0]+120),'Arda! Sınav\nbugün değil mi?!',"comic_relief_bold",size=24)
pg.balloon((900,rows[0]+14,1145,rows[0]+100),(880,rows[0]+128),'Hangi sınav?',"comic_relief_bold",size=24)
pg.panel(R(1),[L_grad((255,214,226),(255,236,200)),L_focus((556,h/2),inner=0.25,n=90,color=(255,255,255),alpha=230,width=4,seed=3),L_tone(alpha=40,step=10),L_img(ch('ogrenci_arda','ifade_05'),340,(556,h+4))])
pg.sfx((220,rows[1]+110),'ŞOK!',110,(255,235,80),angle=-12,font='luckiest_guy',stroke=8)
pg.panel(R(2,x1=600-G/2),[L_bg('sinif',zoom=1.3,ox=0.3),L_img(ch('ogrenci_ece','ifade_05'),270,(300,h+6))])
pg.balloon((M+18,rows[2]+16,M+300,rows[2]+130),(M+250,rows[2]+175),'Matematik!\n2. ders!',"comic_relief_bold",size=23)
pg.panel(R(2,x0=600+G/2),[L_bg('okul_koridor',zoom=1.25,ox=0.6,dark=0.95),L_speed(angle=0,n=60,color=(255,255,255),alpha=200),L_img(ch('ogrenci_arda','poz_02'),h+30,(300,h+30))])
pg.sfx((980,rows[2]+90),'FIRT!',80,(120,200,255),angle=8,font='luckiest_guy',stroke=7)
pg.panel(R(3),[L_bg('okul_cati',zoom=1.0,oy=0.6),L_img(ch('ogrenci_ece','ifade_02'),275,(360,h+6)),L_img(ch('ogrenci_arda','ifade_03'),270,(780,h+6),flip=True)])
pg.balloon((M+430,rows[3]+18,M+760,rows[3]+140),(M+610,rows[3]+160),'Şaka şaka...\nSınav yarın!',"comic_relief_bold",size=24)
pg.sfx((1020,rows[3]+70),'HAHAHA',70,(255,160,60),angle=-8,font='luckiest_guy',stroke=7)
pg.save('/tmp/claude-0/proto/cr-okul-komedisi.jpg')
