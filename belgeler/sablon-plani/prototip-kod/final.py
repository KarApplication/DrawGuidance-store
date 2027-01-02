import sys; sys.path.insert(0,'/tmp/claude-0/comic')
import builder
from builder import *
O='/tmp/claude-0/proto/final/'
import os; os.makedirs(O,exist_ok=True)
M=44
pages={}
# ---------------- NEON ŞEHİR SOYGUNU
pages['neon-1']=dict(polys=[[(M,M),(1200-M,M),(1200-M,540),(M,540)],[(M,564),(632,564),(578,1060),(M,1060)],[(656,564),(1200-M,564),(1200-M,1060),(602,1060)],[(M,1124),(1200-M,1084),(1200-M,1800-M),(M,1800-M)]],panels=[
 dict(bg=('neon_cadde',dict(zoom=1.05,oy=0.35)),grad=((10,0,40),(10,0,40),40),chars=[('ajan_nova','aksiyon_01',0.8,0.76,False,0.98)],vig=0.5,
      caption=('NEO-İSTANBUL, 2087. GECE YARISI.',0.03,0.05,0.48,56)),
 dict(bg=('neon_ara_sokak',dict(zoom=1.25,ox=0.2,oy=0.6,dark=0.75)),chars=[('hacker_ozan','gunluk_01',0.74,0.62,False,0.98)],vig=0.45,
      balloons=[('Kasa kapısı 30 saniye\naçık! Sonra her yer\nalarm.',0.03,0.03,0.5,0.24,'speech',0,21)]),
 dict(bg=('neon_cadde',dict(zoom=1.6,ox=0.75,oy=0.4,dark=0.55,blur=3)),focus=(0.5,0.55,(120,230,255)),chars=[('ajan_nova','ifade_01',0.74,0.5,False,1.0)],
      balloons=[('Otuz saniye mi?\nBana fazla bile.',0.2,0.03,0.66,0.22,'speech',0,23)]),
 dict(bg=('neon_ara_sokak',dict(zoom=1.1,ox=0.5,oy=0.55,dark=0.45,blur=2)),speed=(-4,(150,235,255)),fx=[('fx_c2_09',0.5,0.66,0.5,-8),('fx_c2_08',0.3,0.86,0.45,-5)],
      chars=[('ajan_nova','aksiyon_02',0.8,0.27,False,0.97)],vig=0.55,caption=('Tam 29 saniye sonra...',0.03,0.06,0.3),
      sfx=[('ZAAP!',0.72,0.2,150,(110,235,255),10)],balloons=[('DUR!\nKIPIRDAMA!',0.72,0.66,0.25,0.26,'shout',(1.0,0.9),34)]),
])
pages['neon-2']=dict(layout='L5',panels=[
 dict(bg=('neon_cadde',dict(zoom=1.35,ox=0.72,oy=0.45,dark=0.55)),grad=((40,0,80),(10,0,30),70),chars=[('siborg_kaya','poz_01',0.86,0.74,False,0.98)],vig=0.5,
      caption=('Kasa binasının önünde.',0.03,0.05,0.38),balloons=[('PROTOKOL 7:\nİzinsiz giriş\ntespit edildi.',0.3,0.1,0.3,0.32,'speech',0,23)]),
 dict(bg=('neon_ara_sokak',dict(zoom=2.0,ox=0.3,dark=0.45,blur=3)),focus=(0.5,0.6,(120,230,255)),chars=[('ajan_nova','ifade_03',0.7,0.5,False,1.0)],balloons=[('Bir siborg mu?\nCiddi misin?',0.05,0.03,0.9,0.24,'speech',0,21)]),
 dict(grad=((20,10,60),(70,20,120)),speed=(-10,(150,235,255)),chars=[('ajan_nova','aksiyon_03',0.82,0.48,True,0.97)],sfx=[('ZAP!',0.5,0.12,66,(110,235,255),-10)]),
 dict(grad=((255,240,200),(255,140,60)),focus=(0.5,0.5,(255,255,255)),chars=[('siborg_kaya','aksiyon_01',0.62,0.52,True,0.8)],sfx=[('VUUM!',0.5,0.12,66,(120,90,255),8)]),
 dict(bg=('neon_ara_sokak',dict(zoom=1.6,ox=0.2,oy=0.55,dark=0.55)),chars=[('hacker_ozan','gunluk_01',0.7,0.32,False,0.98)],vig=0.45,
      balloons=[('Kasa açıldı!\nÇipi al ve çık!',0.5,0.05,0.46,0.28,'speech',0,22)]),
 dict(bg=('neon_cadde',dict(zoom=1.25,ox=0.4,oy=0.6,dark=0.5,blur=2)),speed=(0,(150,235,255)),chars=[('ajan_nova','aksiyon_05',0.74,0.34,False,0.97)],
      balloons=[('Çip bende.\nÇıkıyorum!',0.55,0.12,0.41,0.2,'speech',0,22)],caption=('Devam edecek...',0.03,0.03,0.5)),
])
# ---------------- KAYIP HARİTA
pages['harita-1']=dict(layout='L3',panels=[
 dict(bg=('tropik_sahil',dict(oy=0.5)),chars=[('kasif_cem','poz_01',0.74,0.78,False,0.97)],caption=('Pasifik, isimsiz bir ada.',0.03,0.05,0.42),
      balloons=[('Haritaya göre\nhazine burada!',0.4,0.07,0.28,0.26,'speech',0,23)]),
 dict(bg=('orman_harabe',dict(zoom=1.3,ox=0.3,dark=0.85)),chars=[('arkeolog_kemal','gunluk_01',0.72,0.55,False,0.98)],balloons=[('Bu yazıt\n2000 yıllık...',0.04,0.04,0.52,0.24,'speech',0,23)]),
 dict(grad=((255,236,179),(255,183,77)),focus=(0.5,0.55,(255,255,255)),fx=[('it_treasure_02',0.6,0.5,0.62)],sfx=[('PARIL!',0.5,0.15,70,(255,215,64),-6,'luckiest_guy')]),
 dict(bg=('orman_harabe',dict(zoom=1.1,oy=0.7,dark=0.6)),speed=(0,(255,255,255)),fx=[('fx_c7_44',0.62,0.9,0.52),('fx_c9_13',0.35,0.78,0.95)],chars=[('kasif_cem','aksiyon_01',0.76,0.36,False,0.97)],
      sfx=[('GÜM!',0.84,0.18,120,(255,120,40),8)],balloons=[('Tuzak!\nKoş, Kemal!',0.04,0.05,0.26,0.2,'shout',0,26)]),
])
pages['harita-2']=dict(layout='L3s',panels=[
 dict(bg=('orman_harabe',dict(zoom=1.25,oy=0.6,dark=0.6)),chars=[('kasif_cem','poz_01',0.8,0.25,False,0.98),('arkeolog_kemal','gunluk_04',0.72,0.72,False,0.98)],
      caption=('Tuzaktan kıl payı kurtuldular...',0.03,0.05,0.44),balloons=[('Harita bu tapınağı\ngösteriyor.',0.35,0.22,0.27,0.2,'speech',0,22),('Duvardaki semboller\nharitayla aynı!',0.62,0.04,0.34,0.2,'speech',1,22)]),
 dict(grad=((50,32,18),(150,92,40)),focus=(0.5,0.6,(255,220,150)),chars=[('kasif_cem','ifade_05',0.7,0.45,False,1.0)],balloons=[('Şşş...\nBir ses duydum.',0.05,0.03,0.6,0.24,'speech',0,22)]),
 dict(bg=('orman_harabe',dict(zoom=2.2,ox=0.8,dark=0.35,blur=3)),vig=0.6,chars=[('korsan_kaptan','ifade_02',0.7,0.6,False,1.0)],balloons=[('Hazineyi bulduğunuz\niçin teşekkürler!',0.12,0.03,0.74,0.24,'speech',0,21)]),
 dict(bg=('orman_harabe',dict(zoom=1.5,ox=0.5,oy=0.7,dark=0.5)),fx=[('it_treasure_03',0.2,0.52,0.96)],chars=[('arkeolog_kemal','poz_02',0.7,0.36,False,0.95),('korsan_kaptan','aksiyon_03',0.76,0.8,False,0.97),('kasif_cem','ifade_04',0.62,0.18,False,1.0)],
      sfx=[('KLİK!',0.93,0.1,70,(255,220,80),10)],balloons=[('Korsan Kaptan\nKara Rüzgâr!',0.02,0.2,0.28,0.24,'shout',2,22)],caption=('Devam edecek...',0.03,0.04,0.26)),
])
# ---------------- KAHRAMAN DOĞUYOR
pages['kahraman-1']=dict(layout='L3s',panels=[
 dict(bg=('yikik_sehir',dict(oy=0.5,dark=0.8)),fx=[('fx_c7_39',0.35,0.3,0.55)],caption=('Şehir yanıyor. Umut bitti mi?',0.03,0.05,0.5)),
 dict(bg=('yikik_sehir',dict(zoom=1.8,ox=0.2,dark=0.6,blur=2)),chars=[('elif','ifade_05',0.72,0.55,False,1.0)],balloons=[('Biri bize\nyardım etsin!',0.04,0.03,0.58,0.24,'speech',0,22)]),
 dict(grad=((255,245,200),(255,200,80)),focus=(0.5,0.6,(255,255,255)),chars=[('kaptan_hilal','ifade_01',0.74,0.48,False,1.0)],balloons=[('Korkma.',0.58,0.04,0.38,0.18,'speech',0,22)]),
 dict(bg=('cati_teras',dict(oy=0.3,dark=0.7)),fx=[('fx_c2_01',0.75,0.5,0.6)],chars=[('kaptan_hilal','aksiyon_05',0.74,0.5,False,0.97)],sfx=[('ŞUUUŞ!',0.82,0.2,100,(255,230,80),-8)],balloons=[('Ben buradayım!',0.03,0.06,0.3,0.18,'shout',0,26)]),
])
pages['kahraman-2']=dict(layout='BIG',panels=[
 dict(bg=('yikik_sehir',dict(oy=0.45,dark=0.65)),grad=((255,80,0),(40,0,0),50),fx=[('fx_c9_04',0.4,0.2,0.62),('fx_c8_07',0.16,0.55,0.5,-10)],
      chars=[('ates_yumruk','poz_01',0.52,0.25,False,0.96),('kaptan_hilal','aksiyon_02',0.5,0.75,True,0.94)],caption=('Ama Ateş Yumruk hazırlıklıydı.',0.03,0.04,0.46),
      balloons=[('Bir pelerinli\ndaha mı? Ne tatlı.',0.3,0.2,0.28,0.13,'speech',0,23),('Şehri rahat\nbırak!',0.7,0.2,0.26,0.12,'shout',1,24)]),
 dict(grad=((255,250,220),(255,190,60)),speed=(-15,(255,255,255)),chars=[('kaptan_hilal','aksiyon_03',0.72,0.52,False,0.94)],sfx=[('BAM!',0.66,0.14,100,(230,40,40),-12)]),
 dict(bg=('yikik_sehir',dict(zoom=2,ox=0.6,dark=0.75,blur=3)),grad=((255,220,150),(255,220,150),50),chars=[('elif','ifade_02',0.72,0.5,False,1.0)],balloons=[('Kaptan Hilal...\nTeşekkürler!',0.26,0.03,0.68,0.2,'speech',0,22)],caption=('Devam edecek...',0.5,0.9,0.46)),
])
# ---------------- MANGA: KILIÇ DÜELLOSU
MP=dict(gray=True,paper=(255,255,255),cfill=(255,255,255),cfont='special_elite')
pages['kilic-1']=dict(polys=[[(M,M),(1200-M,M),(1200-M,500),(M,470)],[(640,500),(1200-M,524),(1200-M,1000),(610,1000)],[(M,496),(616,500),(586,1000),(M,1000)],[(620,1024),(1200-M,1024),(1200-M,1380),(560,1440)],[(M,1024),(596,1024),(536,1440),(M,1440)],[(M,1464),(1200-M,1404),(1200-M,1800-M),(M,1800-M)]],**MP,panels=[
 dict(bg=('ucurum_kale_m',dict(zoom=1.1,oy=0.3)),tone=True,tone_r=0.45,caption=('Batı kalesi.\nŞafak vakti.',0.7,0.05,0.27,86)),
 dict(grad=((235,235,235),(140,140,140)),focus=(0.5,0.6,(0,0,0)),chars=[('samuray_kenji','ifade_01',0.72,0.5,False,1.0)],balloons=[('Demek sonunda\ngeldin, Lale.',0.46,0.04,0.5,0.26,'thought',0,22)]),
 dict(bg=('orman_harabe_m',dict(zoom=1.5,ox=0.3,oy=0.5,blur=2)),tone=True,tone_a=80,chars=[('kilicci_lale','ifade_01',0.72,0.52,False,1.0)],balloons=[('Sözümü tutmaya\ngeldim.',0.04,0.03,0.52,0.24,'speech',0,22)]),
 dict(grad=((250,250,250),(200,200,200)),speed=(20,(0,0,0)),chars=[('samuray_kenji','aksiyon_01',0.8,0.52,True,0.9)],sfx=[('VUUŞ',0.7,0.2,80,(255,255,255),-18,'luckiest_guy')]),
 dict(grad=((250,250,250),(200,200,200)),speed=(-20,(0,0,0)),chars=[('kilicci_lale','aksiyon_01',0.8,0.46,False,0.9)]),
 dict(grad=((20,20,20),(60,60,60)),focus=(0.5,0.45,(255,255,255)),fx=[('fx_m6_21',0.55,0.5,0.45)],sfx=[('KLANG!!',0.5,0.55,150,(255,255,255),-6)]),
])
pages['kilic-2']=dict(layout='MG',**MP,panels=[
 dict(grad=((235,235,235),(130,130,130)),focus=(0.5,0.6,(0,0,0)),chars=[('samuray_kenji','ifade_03',0.72,0.5,False,1.0)],balloons=[('Hâlâ aynı\nhızdasın!',0.5,0.03,0.46,0.22,'speech',0,22)]),
 dict(bg=('orman_harabe_m',dict(zoom=1.8,ox=0.3,blur=2)),tone=True,tone_a=70,chars=[('kilicci_lale','ifade_02',0.72,0.55,False,1.0)],balloons=[('Sen ise\nyavaşlamışsın.',0.04,0.03,0.5,0.22,'speech',0,22)]),
 dict(bg=('ucurum_kale_m',dict(zoom=1.3,oy=0.62)),tone=True,tone_r=0.5,chars=[('kilicci_lale','poz_01',0.88,0.18,False,0.98),('samuray_kenji','poz_01',0.88,0.82,True,0.98)],caption=('Rüzgâr bir an durdu.',0.36,0.06,0.28)),
 dict(grad=((250,250,250),(190,190,190)),speed=(15,(0,0,0)),chars=[('samuray_kenji','aksiyon_02',0.78,0.58,True,0.97)],balloons=[('SON\nHAMLE!',0.03,0.04,0.36,0.24,'shout',0,26)]),
 dict(grad=((15,15,15),(70,70,70)),focus=(0.5,0.5,(255,255,255)),chars=[('kilicci_lale','aksiyon_02',0.76,0.56,False,0.97)],sfx=[('ZANN!!',0.3,0.13,84,(255,255,255),-8)],caption=('Sonraki bölümde...',0.36,0.88,0.6)),
])
# ---------------- MANGA: BÜYÜCÜ OKULU
pages['buyucu-1']=dict(layout='MG',**MP,panels=[
 dict(bg=('avlu2',dict(oy=0.4)),tone=True,tone_r=0.4,caption=('Yıldız Akademisi,\nilk gün.',0.52,0.05,0.44,80)),
 dict(grad=((240,240,240),(160,160,160)),focus=(0.5,0.6,(0,0,0)),chars=[('buyucu_efe','ifade_02',0.66,0.52,False,1.0)],balloons=[('Burası\nkocaman!',0.04,0.03,0.52,0.26,'thought',0,22)]),
 dict(bg=('avlu2',dict(zoom=1.4,oy=0.7,blur=1)),chars=[('elf_buyucu_kadin','poz_01',0.86,0.72,True,0.98),('buyucu_efe','poz_01',0.82,0.26,False,0.98)],balloons=[('Yeni misin? Önce\nasanı göster.',0.38,0.04,0.28,0.3,'speech',0,22)]),
 dict(grad=((250,250,250),(190,190,190)),speed=(-20,(0,0,0)),chars=[('buyucu_efe','aksiyon_04',0.78,0.5,False,0.97)],balloons=[('Işık oku!',0.04,0.04,0.44,0.2,'shout',0,26)]),
 dict(grad=((30,30,30),(80,80,80)),fx=[('fx_c0_11',0.9,0.5,0.5)],sfx=[('VUUUM',0.5,0.15,70,(255,255,255),-6,'luckiest_guy')]),
])
pages['buyucu-2']=dict(layout='MG',**MP,panels=[
 dict(grad=((240,240,240),(150,150,150)),focus=(0.5,0.6,(0,0,0)),chars=[('elf_buyucu_kadin','ifade_04',0.72,0.55,False,1.0)],balloons=[('O büyü...\nyasaklı kitaptan!',0.44,0.03,0.52,0.24,'speech',0,22)]),
 dict(bg=('avlu2',dict(zoom=2,ox=0.3,blur=2)),tone=True,tone_a=70,chars=[('buyucu_efe','ifade_05',0.66,0.55,False,1.0)],balloons=[('Ben sadece ışık\nistemiştim!',0.04,0.03,0.6,0.22,'speech',0,22)]),
 dict(bg=('avlu2',dict(zoom=1.2,oy=0.55,dark=0.4)),focus=(0.5,0.45,(255,255,255)),fx=[('fx_c0_11',1.1,0.5,0.62)],chars=[('olu_cagiran_erkek','poz_01',0.8,0.5,False,0.98)],sfx=[('GRROOOH',0.2,0.2,70,(255,255,255),-8,'luckiest_guy')],
      caption=('Kapıdan bir şey çıktı.',0.03,0.84,0.3),balloons=[('Beni kim\nçağırdı?',0.7,0.06,0.26,0.28,'speech',0,22)]),
 dict(grad=((250,250,250),(180,180,180)),focus=(0.75,0.35,(0,0,0)),chars=[('elf_buyucu_kadin','aksiyon_01',0.84,0.45,False,0.97)],balloons=[('Arkama geç!',0.54,0.04,0.42,0.16,'shout',0,24)]),
 dict(grad=((20,20,20),(80,80,80)),speed=(-20,(255,255,255)),chars=[('buyucu_efe','aksiyon_04',0.76,0.55,False,0.97)],balloons=[('Hayır! Bu sefer\nbirlikte!',0.03,0.04,0.5,0.2,'shout',0,23)],caption=('Devam edecek...',0.44,0.88,0.5)),
])
if __name__=='__main__':
    for k,v in pages.items():
        if len(sys.argv)>1 and k not in sys.argv[1:]: continue
        build(v,O+k+'.jpg')
    for q in builder.QA:
        if q[4]: print(q)
    print('done')
