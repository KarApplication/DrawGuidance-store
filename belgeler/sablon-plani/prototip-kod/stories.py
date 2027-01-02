import sys; sys.path.insert(0,'/tmp/claude-0/comic')
from builder import *
O='/tmp/claude-0/proto/'
W_=(255,255,255)
pages={}
pages['cr-kayip-harita']=dict(layout='L3',panels=[
 dict(bg=('tropik_sahil',dict(oy=0.5)),chars=[('kasif_cem','poz_01',0.7,0.78)],caption=('Pasifik, isimsiz bir ada.',0.03,0.05,0.42),
      balloons=[('Haritaya göre\nhazine burada!',0.4,0.06,0.3,0.28,'speech',0)]),
 dict(bg=('orman_harabe',dict(zoom=1.3,ox=0.3,dark=0.85)),chars=[('arkeolog_kemal','gunluk_01',0.72,0.5)],balloons=[('Bu yazıt\n2000 yıllık...',0.05,0.05,0.6,0.26,'speech',0)]),
 dict(grad=((255,236,179),(255,183,77)),focus=(0.5,0.5,(255,255,255)),fx=[('it_treasure_02',0.6,0.5,0.6)],sfx=[('PARIL!',0.5,0.15,70,(255,215,64),-6,'luckiest_guy')]),
 dict(bg=('orman_harabe',dict(zoom=1.1,oy=0.7,dark=0.6)),speed=(0,(255,255,255)),chars=[('kasif_cem','aksiyon_02',0.85,0.3),('arkeolog_kemal','poz_01',0.8,0.75)],
      fx=[('fx_c7_44',0.5,0.9,0.5)],sfx=[('GÜM!',0.85,0.2,120,(255,120,40),8)],balloons=[('Tuzak! Koş!',0.36,0.04,0.28,0.16,'shout',0,30)]),
])
pages['cr-kale-kusatmasi']=dict(layout='BIG',panels=[
 dict(bg=('ucurum_kale',dict(oy=0.4)),fx=[('fx_c1_46',0.3,0.2,0.35),('fx_c7_39',0.25,0.62,0.42)],chars=[('yeniceri_osman','aksiyon_01',0.55,0.22),('akinci_tugrul','aksiyon_01',0.5,0.82,True)],
      caption=('1453 baharı. Surların önünde.',0.03,0.04,0.45),sfx=[('BUUM!',0.62,0.22,130,(255,150,40),-8)],balloons=[('Sancağı\nbırakmayın!',0.3,0.3,0.24,0.14,'shout',0,26)]),
 dict(bg=('ucurum_kale',dict(zoom=2,ox=0.6,dark=0.7,blur=2)),chars=[('yeniceri_osman','ifade_03',0.8,0.5)],balloons=[('İleri!',0.05,0.05,0.4,0.2,'shout',0,30)]),
 dict(bg=('ucurum_kale',dict(zoom=2,ox=0.3,dark=0.7,blur=2)),chars=[('akinci_tugrul','ifade_02',0.78,0.5)],balloons=[('Okçular\nhazır!',0.52,0.05,0.44,0.24,'speech',0)]),
])
pages['cr-kasabaya-yabanci']=dict(layout='L5',cfont='special_elite',cfill=(245,230,200),panels=[
 dict(bg=('col_karakol',dict(oy=0.5)),chars=[('kovboy_riza','poz_01',0.55,0.7)],caption=('Kızgın güneş. Sessiz kasaba.',0.03,0.05,0.45),fx=[('fx_c1_47',0.2,0.88,0.85)]),
 dict(bg=('col_karakol',dict(zoom=2.2,ox=0.2,blur=2)),chars=[('serif','ifade_02',0.85,0.5)],balloons=[('Kimsin\nsen?',0.05,0.04,0.6,0.22,'speech',0,22)]),
 dict(bg=('col_karakol',dict(zoom=2.2,ox=0.8,blur=2)),chars=[('kovboy_riza','ifade_01',0.8,0.5)],balloons=[('Sadece\ngeçiyorum.',0.05,0.04,0.7,0.22,'speech',0,22)]),
 dict(grad=((255,224,178),(230,160,90)),focus=(0.5,0.55,(255,255,255)),chars=[('serif','ifade_04',0.8,0.45)],fx=[('fx_c1_04',0.35,0.85,0.2)]),
 dict(bg=('col_karakol',dict(zoom=1.4,oy=0.7,dark=0.8)),chars=[('kovboy_riza','aksiyon_02',0.85,0.5)],sfx=[('BANG!',0.7,0.18,100,(255,220,60),-10)]),
 dict(bg=('col_karakol',dict(zoom=1.2,ox=0.8,dark=0.8)),chars=[('serif','ifade_05',0.75,0.55)],balloons=[('Şapkam!..\nTamam, geç.',0.05,0.04,0.55,0.24,'speech',0)]),
])
pages['wt-kirmizi-alarm']=dict(layout='WT',paper=(20,24,34),panels=[
 dict(bg=('kutup_us',dict(oy=0.45,dark=0.85)),caption=('Kutup Üssü-7. Saat 03:12.',0.03,0.06,0.42)),
 dict(bg=('kutup_us',dict(zoom=1.8,ox=0.6,dark=0.5,blur=2)),grad=((255,0,0),(255,0,0),40),chars=[('astronot_kaan','ifade_05',0.9,0.3)],sfx=[('BİİP! BİİP!',0.72,0.3,70,(255,80,80),6)],balloons=[('Bu alarm da ne?!',0.55,0.55,0.4,0.3,'speech',0)]),
 dict(bg=('kutup_us',dict(zoom=1.6,ox=0.2,dark=0.55)),fx=[('it_tech_01',0.5,0.75,0.6)],chars=[('robotcu_mert','poz_01',0.92,0.25)],balloons=[('Reaktör ısınıyor!\n10 dakikamız var.',0.45,0.05,0.5,0.35,'speech',0)]),
 dict(bg=('kutup_us',dict(zoom=1.2,oy=0.8,dark=0.6)),speed=(0,(255,120,120)),chars=[('astronot_kaan','poz_03',1.0,0.35,False,1.08),('robotcu_mert','aksiyon_03',1.0,0.72,False,1.05)],balloons=[('Koş!',0.03,0.05,0.2,0.2,'shout',0,30)]),
])
pages['manga-buyucu-okulu']=dict(layout='MG',gray=True,paper=(255,255,255),panels=[
 dict(bg=('avlu2',dict(oy=0.4)),tone=True,tone_r=0.4,caption=('Yıldız Akademisi,\nilk gün.',0.52,0.05,0.44,80)),
 dict(grad=((240,240,240),(160,160,160)),focus=(0.5,0.55,(0,0,0)),chars=[('buyucu_efe','ifade_02',0.72,0.5)],balloons=[('Burası\nkocaman!',0.04,0.04,0.56,0.26,'thought',0)]),
 dict(bg=('avlu2',dict(zoom=1.4,oy=0.7,blur=1)),chars=[('elf_buyucu_kadin','poz_01',0.92,0.75,True),('buyucu_efe','poz_01',0.85,0.25)],balloons=[('Yeni misin?\nÖnce asanı göster.',0.42,0.05,0.34,0.3,'speech',0)]),
 dict(grad=((30,30,30),(80,80,80)),fx=[('fx_c0_11',0.9,0.5,0.5)],sfx=[('VUUUM',0.5,0.15,70,(255,255,255),-6,'luckiest_guy')]),
 dict(grad=((250,250,250),(190,190,190)),speed=(-20,(0,0,0)),chars=[('buyucu_efe','aksiyon_04',0.85,0.5)],balloons=[('Işık okuu!',0.05,0.05,0.5,0.2,'shout',0,26)]),
])
pages['cr-kahraman-doguyor']=dict(layout='L3s',panels=[
 dict(bg=('yikik_sehir',dict(oy=0.5,dark=0.8)),fx=[('fx_c7_39',0.35,0.3,0.55)],caption=('Şehir yanıyor. Umut bitti mi?',0.03,0.05,0.5)),
 dict(bg=('yikik_sehir',dict(zoom=1.8,ox=0.2,dark=0.6,blur=2)),chars=[('elif','ifade_05',0.78,0.5)],balloons=[('Biri bize\nyardım etsin!',0.05,0.04,0.6,0.26,'speech',0)]),
 dict(grad=((255,245,200),(255,200,80)),focus=(0.5,0.6,(255,255,255)),chars=[('kaptan_hilal','ifade_01',0.82,0.5)],balloons=[('Korkma.',0.55,0.04,0.42,0.2,'speech',0)]),
 dict(bg=('cati_teras',dict(oy=0.3,dark=0.7)),fx=[('fx_c2_01',0.9,0.5,0.55)],chars=[('kaptan_hilal','aksiyon_05',0.92,0.5)],sfx=[('ŞUUUŞ!',0.8,0.2,110,(255,230,80),-8)],balloons=[('Ben buradayım!',0.03,0.05,0.3,0.18,'shout',0,26)]),
])
pages['manga-son-raunt']=dict(layout='S4',gray=True,paper=(255,255,255),panels=[
 dict(bg=('depo',dict(oy=0.5)),tone=True,caption=('12. raunt.',0.03,0.08,0.2)),
 dict(grad=((230,230,230),(150,150,150)),focus=(0.5,0.5,(0,0,0)),chars=[('boksor_emre','poz_01',0.95,0.5)],balloons=[('Bacaklarım\ntitriyor...',0.62,0.08,0.3,0.4,'thought',0)]),
 dict(grad=((255,255,255),(200,200,200)),speed=(0,(0,0,0)),chars=[('boksor_emre','aksiyon_01',0.95,0.45)],sfx=[('ŞAAK!',0.82,0.35,110,(255,255,255),-10)]),
 dict(grad=((20,20,20),(70,70,70)),focus=(0.5,0.5,(255,255,255)),chars=[('boksor_emre','aksiyon_02',0.95,0.5)],sfx=[('K.O.!!',0.82,0.4,130,(255,255,255),8)]),
])
pages['cr-buhar-sehri']=dict(layout='L3',cfill=(230,210,170),cfont='special_elite',panels=[
 dict(bg=('fabrika',dict(oy=0.4)),fx=[('fx_c1_46',0.35,0.85,0.2)],caption=('Bakır Vadi, 1889.',0.03,0.05,0.35)),
 dict(bg=('fabrika',dict(zoom=1.6,ox=0.2,dark=0.8)),chars=[('mucit_volkan','poz_01',0.75,0.5)],balloons=[('Uçan makinem\nneredeyse hazır!',0.05,0.04,0.7,0.24,'speech',0)]),
 dict(bg=('fabrika',dict(zoom=1.6,ox=0.8,dark=0.8)),chars=[('simyaci_kadin','gunluk_01',0.75,0.5)],balloons=[('Yakıtı ben\nkarıştırdım...',0.25,0.04,0.7,0.24,'speech',0)]),
 dict(bg=('fabrika',dict(zoom=1.1,oy=0.7,dark=0.7)),fx=[('fx_c7_44',0.6,0.55,0.5)],chars=[('mucit_volkan','aksiyon_01',0.6,0.2)],sfx=[('KA-BUUM!',0.68,0.16,120,(255,170,60),-6)],balloons=[('Biraz fazla\nkarıştırmışsın!',0.03,0.04,0.3,0.24,'speech',(0.2,0.45))]),
])
pages['cr-enkazdan-kacis']=dict(layout='L5',panels=[
 dict(bg=('yikik_bina',dict(oy=0.5,dark=0.8)),fx=[('fx_c1_45',0.3,0.2,0.3)],caption=('Deprem sonrası, 2. saat.',0.03,0.05,0.4)),
 dict(bg=('yikik_merdiven',dict(zoom=1.6,dark=0.7)),chars=[('komando_baris','poz_01',0.85,0.5)],balloons=[('Sesimi\nduyan var mı?',0.05,0.04,0.8,0.24,'speech',0,22)]),
 dict(grad=((220,220,220),(120,120,120)),focus=(0.5,0.6,(255,255,255)),fx=[('fx_c1_05',0.6,0.5,0.5)]),
 dict(bg=('yikik_merdiven',dict(zoom=1.8,ox=0.8,dark=0.6)),chars=[('asker_mert','ifade_02',0.8,0.5)],balloons=[('Buradayım!',0.05,0.04,0.8,0.2,'shout',0,22)]),
 dict(bg=('yikik_bina',dict(zoom=1.4,ox=0.3,dark=0.7)),chars=[('komando_baris','aksiyon_19',0.9,0.5)],sfx=[('ÇATIRT',0.5,0.15,70,(255,200,80),-6)]),
 dict(bg=('yikik_bina',dict(zoom=1.2,ox=0.7,dark=0.85)),chars=[('asker_mert','poz_01',0.8,0.35),('komando_baris','poz_01',0.8,0.72)],balloons=[('Kurtulduk.',0.55,0.04,0.42,0.2,'speech',1)]),
])
import traceback
for k,v in pages.items():
    if len(sys.argv)>1 and k not in sys.argv[1:]: continue
    try: build(v,O+k+'.jpg'); print('ok',k)
    except Exception as e: traceback.print_exc()
