// Bu dosya `ios/tools/sci-port/port.py` ile Android `SciChoices.kt`'den üretilir; elle değiştirmeyin.
import Foundation

/// v64 K13 yeni şekillerin seçenek ve uyarı kimliği → Türkçe metni (uygulama `i18n` tablosundan çevirir). 
enum SciChoices {
    static let names: [String: String] = [
        "lever_1": "Destek ortada", "lever_2": "Yük ortada", "lever_3": "Kuvvet ortada", "series": "Seri", "parallel": "Paralel",
        "gear_teeth": "Dişli", "gear_belt": "Düz kayış", "gear_cross": "Çapraz kayış",
        "vessel_straight": "Düz kap", "vessel_wide": "Yukarı genişleyen kap", "vessel_narrow": "Yukarı daralan kap", "brick_flat": "Yatık", "brick_side": "Dik",
        "exp_length": "Boyca", "exp_area": "Yüzeyce", "exp_volume": "Hacimce", "heat_conduction": "İletim", "heat_convection": "Konveksiyon", "heat_radiation": "Işıma",
        "pv_isothermal": "Sabit sıcaklık", "pv_isobaric": "Sabit basınç", "pv_isochoric": "Sabit hacim", "pv_adiabatic": "Isı alışverişsiz",
        "ckt_bridge": "Wheatstone köprüsü", "ckt_divider": "Gerilim bölücü", "rc_charge": "Dolma", "rc_discharge": "Boşalma", "rect_half": "Yarım dalga", "rect_full": "Tam dalga (köprü)",
        "gate_and": "VE", "gate_or": "VEYA", "gate_not": "DEĞİL", "gate_nand": "VE DEĞİL", "gate_nor": "VEYA DEĞİL", "gate_xor": "ÖZEL VEYA", "bit_a": "A = 1", "bit_b": "B = 1",
        "wire_straight": "Düz tel", "wire_loop": "Halka", "wire_coil": "Akım makarası", "lor_charge": "Hareketli yük", "lor_wire": "Akım geçen tel", "gen_generator": "Jeneratör", "gen_motor": "Motor",
        "show_equi": "Eş potansiyel çizgiler", "es_induce": "Etki ile", "es_touch": "Dokunma ile", "es_ground": "Topraklama", "rod_negative": "Eksi yüklü çubuk", "rod_positive": "Artı yüklü çubuk", "cage_off": "Kafesi kaldır",
        "str_fixed": "İki ucu bağlı tel", "pipe_open": "İki ucu açık boru", "pipe_closed": "Bir ucu kapalı boru", "rip_refract": "Kırılma", "rip_reflect": "Yansıma", "slit_double": "Çift yarık", "slit_single": "Tek yarık",
        "mir_concave": "Çukur ayna", "mir_convex": "Tümsek ayna", "eye_normal": "Kusursuz göz", "eye_myopia": "Miyop", "eye_hyperopia": "Hipermetrop", "eye_glasses": "Gözlüklü",
        "mix_light": "Işık (toplamsal)", "mix_paint": "Boya (çıkarmalı)", "mix_a_off": "1. rengi kapat", "mix_b_off": "2. rengi kapat", "mix_c_off": "3. rengi kapat",
        "no_paper": "Kâğıdı kaldır", "no_alu": "Alüminyumu kaldır", "no_lead": "Kurşunu kaldır", "hide_reading": "Değeri gizle", "met_volt": "Voltmetre", "met_amp": "Ampermetre",
        "salt_kno3": "Potasyum nitrat (KNO₃)", "salt_nacl": "Yemek tuzu (NaCl)", "salt_kcl": "Potasyum klorür (KCl)", "salt_co2": "Karbondioksit gazı (CO₂)",
        "sep_filter": "Süzme", "sep_magnet": "Mıknatısla ayırma", "sep_funnel": "Ayırma hunisi", "sep_evaporate": "Buharlaştırma", "sep_chroma": "Kromatografi",
        "bond_ionic": "İyonik", "bond_covalent": "Apolar kovalent", "bond_polar": "Polar kovalent", "bond_metallic": "Metalik", "bond_hydrogen": "Hidrojen bağı", "bond_dipole": "Dipol–dipol", "bond_london": "London kuvvetleri",
        "rx_synth": "Sentez", "rx_decomp": "Analiz (ayrışma)", "rx_single": "Tekli yer değiştirme", "rx_double": "İkili yer değiştirme (çökelme)", "rx_burn": "Yanma", "rx_neutral": "Nötrleşme", "with_catalyst": "Katalizörlü",
        "rate_time": "Derişim–zaman", "rate_conc": "Hız–derişim", "rate_temp": "Hız sabiti–sıcaklık", "wrong_orientation": "Yanlış yönelme",
        "eq_add_n2": "N₂ ekle", "eq_add_nh3": "NH₃ ekle", "eq_heat": "Isıt", "eq_cool": "Soğut", "eq_compress": "Hacmi küçült", "eq_expand": "Hacmi büyüt", "eq_catalyst": "Katalizör ekle",
        "acid_strong": "Kuvvetli asit", "acid_weak": "Zayıf asit", "ind_universal": "Evrensel indikatör", "ind_litmus": "Turnusol", "ind_methyl": "Metil oranj", "ind_phenol": "Fenolftalein",
        "metal_zn": "Çinko (Zn)", "metal_cu": "Bakır (Cu)", "metal_ag": "Gümüş (Ag)", "metal_fe": "Demir (Fe)", "metal_mg": "Magnezyum (Mg)", "metal_al": "Alüminyum (Al)", "metal_ni": "Nikel (Ni)", "metal_pb": "Kurşun (Pb)",
        "el_water": "Su", "el_nacl": "Erimiş NaCl", "el_cuso4": "CuSO₄ çözeltisi", "no_water": "Susuz ortam", "no_oxygen": "Oksijensiz ortam", "zinc_coat": "Çinko kaplı",
        "gas_boyle": "Boyle (sabit sıcaklık)", "gas_charles": "Charles (sabit basınç)", "gas_gaylussac": "Gay-Lussac (sabit hacim)", "mix_dalton": "Kısmi basınç", "mix_graham": "Difüzyon",
        "poly_pe": "Eten (polietilen)", "poly_pvc": "Vinil klorür (PVC)", "poly_pp": "Propen (polipropilen)", "poly_ptfe": "Tetrafloroeten (teflon)",
        "vs_cylinder": "Dereceli silindir", "vs_beaker": "Beher", "vs_flask": "Erlenmayer", "vs_tube": "Deney tüpü", "vs_volumetric": "Balon joje", "vs_burette": "Büret", "liq_blue": "Mavi", "liq_red": "Kırmızı", "liq_green": "Yeşil", "liq_yellow": "Sarı", "liq_none": "Renksiz", "heating": "Isıtılıyor"]
    /// Çizimi engellemeyen uyarılar. 
    static let notes: [String: String] = [
        "NO_COLLISION": "Bu hızlarla cisimler çarpışmaz: 1. cisim 2. cisme yetişemiyor.",
        "LEVER_ARMS": "Bu kaldıraç türünde kolların sırası böyle olamaz: yük ortadaysa kuvvet kolu, kuvvet ortadaysa yük kolu daha uzundur.",
        "TOO_LOW": "Cisim ikinci tepeyi aşamaz: kalan enerji o yüksekliğe yetmiyor.",
        "HEAVY_ON_TOP": "Üstteki sıvı daha yoğun: gerçekte dibe çöker, sıvılar yer değiştirir.",
        "NET_SYNTAX": "Devre okunamadı. Örnek yazım: 4 + (6 // 12). + seri, // paralel bağlar; en çok 9 direnç, hepsi sıfırdan büyük.",
        "FUSE_BLOWN": "Toplam akım sigortanın sınırını aşıyor: sigorta atar.",
        "SHOCK_WAVE": "Kaynak sesten hızlı: dalgalar üst üste binip şok dalgası (koni) oluşturur.",
        "IMAGE_INFINITE": "Cisim odakta: yansıyan ışınlar paraleldir, görüntü sonsuzda oluşur.",
        "FIBER_LEAK": "Işın kılıfa kritik açıdan küçük açıyla geliyor: tam yansıma olmaz, ışık dışarı kaçar.",
        "BELOW_THRESHOLD": "Foton enerjisi bağlanma enerjisinden küçük: elektron sökülmez.",
        "OUT_OF_RANGE_TOOL": "Değer aletin ölçeğini aşıyor; daha büyük ölçekli alet kullanın.",
        "BOIL_BELOW_MELT": "Kaynama noktası erime noktasından büyük olmalı.",
        "EA_BELOW_DH": "Endotermik tepkimede aktivasyon enerjisi en az tepkime entalpisi kadardır; çizimde o değer kullanıldı.",
        "BUFFER_EXCEEDED": "Eklenen miktar tamponun kapasitesini aşıyor: pH artık korunmaz.",
        "SAME_ELECTRODE": "İki yarı hücre aynı: gerilim oluşmaz. Farklı metal ya da farklı derişim seçin.",
        "OVERFLOW": "Sıvının hacmi kabın hacminden büyük: taşar.",
        "COLD_HOTTER": "Soğuk kaynak sıcak kaynaktan daha sıcak olamaz; bu değerlerle makine iş yapmaz."]
}
