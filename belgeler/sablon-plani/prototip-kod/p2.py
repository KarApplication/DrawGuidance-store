import sys; sys.path.insert(0,'/tmp/claude-0/comic')
from builder import *
O='/tmp/claude-0/proto/v2/'
pages={}
pages['cr-neon-sehir-2']=dict(layout='L5',panels=[
 dict(bg=('neon_cadde',dict(zoom=1.35,ox=0.72,oy=0.45,dark=0.55)),grad=((40,0,80),(10,0,30),70),chars=[('siborg_kaya','poz_01',0.95,0.74)],vig=0.5,
      caption=('Kasa binasının önünde.',0.03,0.05,0.38),balloons=[('PROTOKOL 7:\nİzinsiz giriş\ntespit edildi.',0.28,0.08,0.3,0.34,'speech',0,23)]),
 dict(bg=('neon_ara_sokak',dict(zoom=2.0,ox=0.3,dark=0.45,blur=3)),focus=(0.5,0.45,(120,230,255)),chars=[('ajan_nova','ifade_03',0.88,0.5)],balloons=[('Bir siborg mu?\nCiddi misin?',0.06,0.03,0.88,0.24,'speech',0,21)]),
 dict(grad=((20,10,60),(70,20,120)),speed=(-25,(150,235,255)),chars=[('ajan_nova','aksiyon_03',0.95,0.5)],sfx=[('ZAP!',0.74,0.18,72,(110,235,255),-10)]),
 dict(grad=((255,240,200),(255,140,60)),focus=(0.5,0.5,(255,255,255)),chars=[('siborg_kaya','ifade_06',0.86,0.52)],fx=[('fx_m6_02',0.34,0.1,0.42)],sfx=[('BLAM!',0.62,0.13,70,(255,90,40),8)]),
 dict(bg=('neon_ara_sokak',dict(zoom=1.6,ox=0.2,oy=0.55,dark=0.55)),chars=[('hacker_ozan','gunluk_01',0.7,0.3)],vig=0.45,
      balloons=[('Kasa açıldı!\nÇipi al ve çık!',0.52,0.05,0.44,0.3,'speech',0,22)]),
 dict(bg=('neon_cadde',dict(zoom=1.25,ox=0.4,oy=0.6,dark=0.5,blur=2)),speed=(0,(150,235,255)),chars=[('ajan_nova','aksiyon_05',0.82,0.36)],
      balloons=[('Çip bende.\nÇıkıyorum!',0.56,0.04,0.4,0.22,'speech',0,22)],caption=('Devam edecek...',0.5,0.88,0.46)),
])
pages['cr-kayip-harita-2']=dict(layout='L3s',panels=[
 dict(bg=('orman_harabe',dict(zoom=1.25,oy=0.6,dark=0.6)),chars=[('kasif_cem','poz_01',0.8,0.25),('arkeolog_kemal','gunluk_02',0.78,0.75)],
      caption=('Tuzaktan kıl payı kurtuldular...',0.03,0.05,0.44),balloons=[('Harita bu tapınağı\ngösteriyor.',0.36,0.22,0.27,0.2,'speech',0,22),('Duvardaki semboller\nharitayla aynı!',0.62,0.04,0.34,0.2,'speech',1,22)]),
 dict(grad=((50,32,18),(150,92,40)),focus=(0.5,0.5,(255,220,150)),chars=[('kasif_cem','ifade_05',0.82,0.45)],balloons=[('Şşş...\nBir ses duydum.',0.05,0.04,0.62,0.26,'speech',0,22)]),
 dict(bg=('orman_harabe',dict(zoom=2.2,ox=0.8,dark=0.35,blur=3)),vig=0.6,chars=[('korsan_kaptan','ifade_02',0.84,0.55)],balloons=[('Hazineyi bulduğunuz\niçin teşekkürler!',0.14,0.04,0.82,0.26,'speech',0,21)]),
 dict(bg=('orman_harabe',dict(zoom=1.5,ox=0.5,oy=0.7,dark=0.5)),fx=[('it_treasure_03',0.26,0.5,0.97)],chars=[('korsan_kaptan','aksiyon_03',0.95,0.78),('kasif_cem','ifade_04',0.5,0.14),('arkeolog_kemal','ifade_07',0.48,0.3)],
      sfx=[('KLİK!',0.9,0.12,80,(255,220,80),10)],balloons=[('Korsan Kaptan\nKara Rüzgâr!',0.02,0.05,0.3,0.24,'shout',1,22)],caption=('Devam edecek...',0.38,0.06,0.26)),
])
pages['cr-kahraman-doguyor-2']=dict(layout='BIG',panels=[
 dict(bg=('yikik_sehir',dict(oy=0.45,dark=0.65)),grad=((255,80,0),(40,0,0),50),fx=[('fx_c9_04',0.4,0.2,0.62),('fx_c8_03',0.3,0.08,0.95),('fx_c8_07',0.18,0.55,0.45,-10)],
      chars=[('ates_yumruk','poz_01',0.6,0.24,False,0.97),('kaptan_hilal','aksiyon_02',0.6,0.74,True,0.95)],caption=('Ama Ateş Yumruk hazırlıklıydı.',0.03,0.04,0.46),
      balloons=[('Bir pelerinli\ndaha mı? Ne tatlı.',0.33,0.06,0.3,0.14,'speech',0,23),('Şehri rahat\nbırak!',0.72,0.1,0.25,0.12,'shout',1,24)],sfx=[('FUUŞ!',0.5,0.78,100,(255,200,60),-8)]),
 dict(grad=((255,250,220),(255,190,60)),speed=(-15,(255,255,255)),chars=[('kaptan_hilal','aksiyon_03',0.7,0.45,False,0.95)],sfx=[('BAM!',0.66,0.16,100,(230,40,40),-12)]),
 dict(bg=('yikik_sehir',dict(zoom=2,ox=0.6,dark=0.75,blur=3)),grad=((255,220,150),(255,220,150),50),chars=[('elif','ifade_02',0.8,0.5)],balloons=[('Kaptan Hilal...\nTeşekkürler!',0.3,0.03,0.64,0.2,'speech',0,22)],caption=('Devam edecek...',0.5,0.9,0.46)),
])
pages['manga-kilic-duellosu-2']=dict(layout='MG',gray=True,paper=(255,255,255),cfill=(255,255,255),cfont='special_elite',panels=[
 dict(grad=((235,235,235),(130,130,130)),focus=(0.5,0.5,(0,0,0)),chars=[('samuray_kenji','ifade_03',0.86,0.5)],balloons=[('Hâlâ aynı\nhızdasın!',0.52,0.04,0.44,0.24,'speech',0,22)]),
 dict(bg=('orman_harabe_m',dict(zoom=1.8,ox=0.3,blur=2)),tone=True,tone_a=70,chars=[('kilicci_lale','ifade_02',0.86,0.52)],balloons=[('Sen ise\nyavaşlamışsın.',0.04,0.04,0.5,0.24,'speech',0,22)]),
 dict(bg=('ucurum_kale_m',dict(zoom=1.3,oy=0.62)),tone=True,tone_r=0.5,chars=[('kilicci_lale','poz_01',0.92,0.18),('samuray_kenji','poz_01',0.92,0.82,True)],caption=('Rüzgâr bir an durdu.',0.36,0.06,0.28)),
 dict(grad=((250,250,250),(190,190,190)),speed=(15,(0,0,0)),chars=[('samuray_kenji','aksiyon_02',0.8,0.56,True)],balloons=[('SON\nHAMLE!',0.03,0.04,0.38,0.24,'shout',0,26)]),
 dict(grad=((15,15,15),(70,70,70)),focus=(0.5,0.5,(255,255,255)),chars=[('kilicci_lale','aksiyon_02',0.78,0.56)],sfx=[('ZANN!!',0.3,0.13,84,(255,255,255),-8)],caption=('Sonraki bölümde...',0.36,0.88,0.6)),
])
pages['manga-buyucu-okulu-2']=dict(layout='MG',gray=True,paper=(255,255,255),cfill=(255,255,255),cfont='special_elite',panels=[
 dict(grad=((240,240,240),(150,150,150)),focus=(0.5,0.5,(0,0,0)),chars=[('elf_buyucu_kadin','ifade_04',0.86,0.55)],balloons=[('O büyü...\nyasaklı kitaptan!',0.46,0.04,0.5,0.26,'speech',0,22)]),
 dict(bg=('avlu2',dict(zoom=2,ox=0.3,blur=2)),tone=True,tone_a=70,chars=[('buyucu_efe','ifade_05',0.86,0.5)],balloons=[('Ben sadece ışık\nistemiştim!',0.04,0.04,0.6,0.24,'speech',0,22)]),
 dict(bg=('avlu2',dict(zoom=1.2,oy=0.55,dark=0.4)),focus=(0.5,0.45,(255,255,255)),fx=[('fx_c0_11',1.1,0.5,0.62)],chars=[('olu_cagiran_erkek','poz_01',0.8,0.5)],sfx=[('GRROOOH',0.2,0.2,70,(255,255,255),-8,'luckiest_guy')],
      caption=('Kapıdan bir şey çıktı.',0.03,0.84,0.3),balloons=[('Beni kim\nçağırdı?',0.7,0.06,0.26,0.28,'speech',0,22)]),
 dict(grad=((250,250,250),(180,180,180)),focus=(0.75,0.35,(0,0,0)),chars=[('elf_buyucu_kadin','aksiyon_01',0.9,0.45)],balloons=[('Arkama geç!',0.52,0.04,0.44,0.18,'shout',0,24)]),
 dict(grad=((20,20,20),(80,80,80)),speed=(-20,(255,255,255)),chars=[('buyucu_efe','aksiyon_04',0.92,0.5)],balloons=[('Hayır! Bu sefer\nbirlikte!',0.04,0.04,0.56,0.22,'shout',0,23)],caption=('Devam edecek...',0.44,0.88,0.5)),
])
for k,v in pages.items():
    if len(sys.argv)>1 and k not in sys.argv[1:]: continue
    build(v,O+k+'.jpg'); print('ok',k)
