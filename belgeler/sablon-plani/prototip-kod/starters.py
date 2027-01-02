import sys; sys.path.insert(0,'/tmp/claude-0/comic')
from builder import *
O='/tmp/claude-0/proto/'
S=dict(starter=True)
pages={}
def sp(d): d.update(S); return d
pages['bs-gunluk-hayat']=sp(dict(layout='L3',panels=[
 dict(bg=('sonbahar_park',dict(oy=0.5)),chars=[('can','gunluk_02',0.72,0.3),('elif','gunluk_01',0.72,0.7,True)],caption=('Bir cumartesi sabahı...',0.03,0.05,0.38),label=[('Genel plan',0.88,0.9)],
      balloons=[('Kahve içelim mi?',0.08,0.2,0.3,0.2,'speech',0),('Olur, ama ben ısmarlıyorum!',0.6,0.08,0.36,0.22,'speech',1)]),
 dict(bg=('sonbahar_park',dict(zoom=2,ox=0.3,blur=2)),chars=[('can','ifade_02',0.78,0.5)],label=[('Yakın plan',0.78,0.9)],balloons=[('Geçen hafta\nne oldu biliyor musun?',0.05,0.04,0.75,0.26,'speech',0)]),
 dict(bg=('sonbahar_park',dict(zoom=2,ox=0.7,blur=2)),chars=[('elif','ifade_03',0.78,0.5)],label=[('Tepki',0.8,0.9)],balloons=[('Anlat hadi!',0.3,0.04,0.6,0.22,'speech',0)]),
 dict(bg=('nehir_park',dict(oy=0.6)),chars=[('can','gunluk_05',0.75,0.35),('elif','gunluk_02',0.75,0.65,True)],label=[('Son kare: espri ya da sürpriz',0.5,0.93)],balloons=[('Buraya\nson sözü yaz.',0.38,0.05,0.26,0.22,'speech',0)]),
]))
pages['bs-ofiste-bir-gun']=sp(dict(layout='L5',panels=[
 dict(bg=('gunbatimi_cadde',dict(oy=0.35)),caption=('Pazartesi. Saat 08:59.',0.03,0.05,0.35),chars=[('zeynep','poz_03',0.7,0.75)],label=[('Açılış',0.1,0.9)]),
 dict(grad=((236,239,241),(176,190,197)),chars=[('zeynep','ifade_04',0.55,0.5)],balloons=[('Rapor nerede?',0.05,0.05,0.9,0.22,'speech',0,22)]),
 dict(grad=((255,243,224),(255,204,128)),focus=(0.5,0.6,(255,255,255)),chars=[('kerem','ifade_05',0.55,0.5)],balloons=[('Hangi rapor?',0.05,0.05,0.9,0.22,'speech',0,22)]),
 dict(grad=((236,239,241),(176,190,197)),fx=[('it_detective_01',0.5,0.5,0.6)],label=[('Nesne yakın planı',0.5,0.9)]),
 dict(grad=((227,242,253),(144,202,249)),chars=[('kerem','gunluk_01',0.9,0.5)],balloons=[('Hazırlıyorum!',0.05,0.04,0.6,0.2,'shout',0,24)],label=[('Hareket',0.82,0.92)]),
 dict(grad=((255,235,238),(244,143,177)),chars=[('zeynep','gunluk_02',0.85,0.5)],balloons=[('Son sözü\nburaya yaz.',0.5,0.04,0.46,0.24,'speech',0)],label=[('Sonuç',0.2,0.92)]),
]))
pages['bs-dedektif-burosu']=sp(dict(layout='L3s',cfill=(240,230,210),cfont='special_elite',panels=[
 dict(bg=('yagmur_cadde',dict(oy=0.5,dark=0.8)),chars=[('dedektif_cemal','gunluk_01',0.72,0.78)],caption=('Yağmur üç gündür dinmiyordu.',0.03,0.05,0.5),label=[('Atmosfer',0.1,0.9)]),
 dict(bg=('kopru_alti',dict(zoom=1.6,dark=0.6,blur=2)),chars=[('dedektif_selin','ifade_02',0.78,0.5)],balloons=[('Kurbanın cebinde\nbu vardı.',0.05,0.04,0.7,0.26,'speech',0)]),
 dict(grad=((60,60,70),(20,20,26)),fx=[('it_detective_26',0.55,0.5,0.55)],label=[('İpucu',0.5,0.9)],sfx=[('?!',0.82,0.2,80,(255,220,80),0,'luckiest_guy')]),
 dict(bg=('kopru_alti',dict(oy=0.6,dark=0.6)),chars=[('dedektif_cemal','aksiyon_02',0.88,0.3),('dedektif_selin','poz_01',0.85,0.72,True)],balloons=[('Katil henüz\nşehirden çıkmadı.',0.38,0.05,0.28,0.22,'speech',0)],label=[('Karar anı',0.88,0.92)]),
]))
pages['bs-okul-aski']=sp(dict(layout='S4',paper=(255,244,246),panels=[
 dict(bg=('sakura_sokak',dict(oy=0.5)),chars=[('ogrenci_ece','poz_04',0.9,0.3)],caption=('İlkbahar. Okul yolu.',0.03,0.08,0.3),label=[('Sahne',0.9,0.85)]),
 dict(grad=((255,228,236),(255,205,220)),tone=True,tone_a=30,chars=[('ogrenci_arda','ifade_09',0.95,0.5)],balloons=[('Bir şey\nsöyleyebilir miyim?',0.62,0.1,0.32,0.5,'speech',0)]),
 dict(grad=((255,240,245),(250,200,215)),focus=(0.5,0.5,(255,255,255)),chars=[('ogrenci_ece','ifade_08',0.95,0.5)],balloons=[('...',0.08,0.15,0.22,0.4,'thought',0)],label=[('Sessiz kare',0.88,0.85)]),
 dict(bg=('okul_cati',dict(oy=0.6)),chars=[('ogrenci_arda','poz_02',0.95,0.35),('ogrenci_ece','poz_01',0.95,0.65,True)],balloons=[('Cevabını\nburaya yaz.',0.42,0.08,0.18,0.4,'speech',1)]),
]))
pages['bs-fantastik-yolculuk']=sp(dict(layout='L5',panels=[
 dict(bg=('orman_ussu',dict(oy=0.5)),chars=[('elf_okcu_silvan','poz_01',0.72,0.25),('kilicci_doruk','ifade_01',0.45,0.78)],caption=('Kuzey Ormanı, yolculuğun 3. günü.',0.03,0.05,0.5),label=[('Ekip tanıtımı',0.88,0.92)]),
 dict(bg=('orman_ussu',dict(zoom=2,ox=0.2,blur=2)),chars=[('elf_okcu_silvan','ifade_02',0.8,0.5)],balloons=[('Bir şey\nyaklaşıyor.',0.05,0.04,0.85,0.22,'speech',0,22)]),
 dict(grad=((30,20,50),(90,40,120)),fx=[('fx_c0_12',0.85,0.5,0.5)],label=[('Tehlike',0.5,0.92)]),
 dict(bg=('orman_ussu',dict(zoom=2,ox=0.8,blur=2)),chars=[('kilicci_doruk','ifade_03',0.8,0.5)],balloons=[('Hazır ol!',0.05,0.04,0.85,0.22,'shout',0,22)]),
 dict(bg=('orman_harabe',dict(zoom=1.3,dark=0.7)),speed=(-15,(255,255,255)),chars=[('elf_okcu_silvan','aksiyon_01',0.85,0.5)],fx=[('fx_c5_31',0.3,0.85,0.3)],label=[('Aksiyon',0.15,0.92)]),
 dict(bg=('ucurum_kale',dict(oy=0.4)),caption=('Devamı: buraya yaz...',0.05,0.8,0.6),label=[('Yeni yer',0.85,0.1)]),
]))
pages['bs-bilim-kurgu']=sp(dict(layout='L3',panels=[
 dict(bg=('neon_cadde',dict(oy=0.4)),chars=[('siborg_kaya','poz_01',0.75,0.78)],caption=('Yıl 2140. Makineler uyanıyor.',0.03,0.05,0.45),label=[('Dünya tanıtımı',0.1,0.9)]),
 dict(bg=('neon_ara_sokak',dict(zoom=1.8,dark=0.6,blur=2)),chars=[('siborg_kaya','ifade_06',0.8,0.5)],balloons=[('Sistemde\nbir hata var.',0.05,0.04,0.7,0.24,'speech',0)]),
 dict(grad=((10,20,40),(20,60,90)),fx=[('it_tech_02',0.6,0.5,0.55)],label=[('Teknoloji yakın planı',0.5,0.9)]),
 dict(bg=('neon_ara_sokak',dict(oy=0.6,dark=0.55)),speed=(0,(120,230,255)),chars=[('siborg_kaya','aksiyon_01',0.7,0.4)],fx=[('fx_c5_33',0.45,0.8,0.45)],sfx=[('ZZT!',0.85,0.2,100,(110,235,255),10)],balloons=[('Son sözü\nburaya yaz.',0.03,0.05,0.24,0.2,'speech',0)]),
]))
pages['bs-tarih']=sp(dict(layout='BIG',cfill=(240,225,190),cfont='special_elite',panels=[
 dict(bg=('avlu',dict(oy=0.5)),chars=[('mogol_atli','poz_01',0.6,0.25),('tufekci_yeniceri','aksiyon_01',0.55,0.78,True)],caption=('Tarih: buraya yaz. Yer: buraya yaz.',0.03,0.04,0.5),label=[('Büyük sahne',0.5,0.94)],
      balloons=[('Teslim ol!',0.32,0.16,0.2,0.1,'shout',0,24),('Asla!',0.66,0.2,0.16,0.09,'shout',1,24)]),
 dict(bg=('avlu',dict(zoom=2,ox=0.3,blur=2,dark=0.8)),chars=[('mogol_atli','ifade_03',0.8,0.5)],balloons=[('Bu topraklar\nbizim!',0.05,0.04,0.55,0.24,'speech',0)]),
 dict(bg=('avlu',dict(zoom=2,ox=0.7,blur=2,dark=0.8)),chars=[('tufekci_yeniceri','ifade_02',0.8,0.5)],balloons=[('Cevabı\nburaya yaz.',0.5,0.04,0.46,0.24,'speech',0)]),
]))
pages['bs-spor']=sp(dict(layout='L3',panels=[
 dict(bg=('okul_cati',dict(oy=0.5)),chars=[('dansci_bora','aksiyon_01',0.75,0.7)],caption=('Final günü.',0.03,0.05,0.25),label=[('Mekân',0.1,0.9)]),
 dict(grad=((255,243,224),(255,183,77)),focus=(0.5,0.6,(255,255,255)),chars=[('dansci_bora','ifade_01',0.75,0.5)],balloons=[('Bu sefer\nkazanacağım.',0.05,0.04,0.7,0.24,'speech',0)]),
 dict(grad=((227,242,253),(100,181,246)),speed=(0,(255,255,255)),chars=[('dansci_bora','aksiyon_02',0.9,0.5)],sfx=[('HOP!',0.8,0.2,80,(255,235,60),8,'luckiest_guy')]),
 dict(bg=('okul_cati',dict(zoom=1.2,oy=0.7)),chars=[('dansci_bora','aksiyon_03',0.85,0.35)],fx=[('fx_c5_06',0.4,0.7,0.3)],balloons=[('Zafer sözünü\nburaya yaz.',0.58,0.1,0.3,0.24,'speech',0)],label=[('Zafer karesi',0.85,0.92)]),
]))
pages['bs-korku']=sp(dict(layout='MG',gray=True,paper=(12,12,14),panels=[
 dict(bg=('yagmur_gece_manga',dict(oy=0.5,dark=0.6)),caption=('Gece yarısı.\nSokak lambası söndü.',0.5,0.05,0.46,80),label=[('Gerilim',0.2,0.9)]),
 dict(grad=((40,40,40),(0,0,0)),chars=[('olu_cagiran_kadin','ifade_04',0.7,0.5)],balloons=[('Arkanda...',0.05,0.04,0.6,0.22,'thought',0)]),
 dict(bg=('yagmur_gece_manga',dict(zoom=1.4,oy=0.7,dark=0.4)),chars=[('suikastci_erkek','poz_01',0.95,0.8,True)],vig=0.8,label=[('Gölge',0.15,0.92)]),
 dict(grad=((20,20,20),(0,0,0)),fx=[('fx_c0_10',0.8,0.5,0.5)],sfx=[('KRRR',0.5,0.15,70,(255,255,255),-6,'luckiest_guy')]),
 dict(grad=((250,250,250),(150,150,150)),focus=(0.5,0.5,(0,0,0)),chars=[('olu_cagiran_kadin','ifade_05',0.78,0.5)],balloons=[('Çığlığı\nburaya yaz!',0.05,0.04,0.5,0.24,'shout',0,22)]),
]))
pages['bs-vahsi-bati']=sp(dict(layout='WT',paper=(60,36,24),cfill=(245,230,200),cfont='special_elite',panels=[
 dict(bg=('col_karakol',dict(oy=0.5)),caption=('Sınır kasabası, öğle vakti.',0.03,0.08,0.4),label=[('Açılış',0.9,0.88)]),
 dict(bg=('col_karakol',dict(zoom=1.8,ox=0.3,blur=2)),chars=[('serif','ifade_01',0.95,0.25)],balloons=[('Kasabadan\nçık, yabancı.',0.52,0.08,0.42,0.38,'speech',0)]),
 dict(bg=('col_karakol',dict(zoom=1.8,ox=0.8,blur=2)),chars=[('kovboy_riza','gunluk_01',0.95,0.72)],balloons=[('Cevabı\nburaya yaz.',0.05,0.08,0.4,0.38,'speech',0)]),
 dict(bg=('col_karakol',dict(zoom=1.2,oy=0.7,dark=0.8)),chars=[('kovboy_riza','aksiyon_01',0.75,0.3),('serif','ifade_06',0.6,0.8,True)],sfx=[('BANG!',0.55,0.2,100,(255,220,60),-8)],label=[('Düello',0.5,0.92)]),
]))
import traceback
for k,v in pages.items():
    if len(sys.argv)>1 and k not in sys.argv[1:]: continue
    try: build(v,O+k+'.jpg'); print('ok',k)
    except Exception as e: traceback.print_exc()
