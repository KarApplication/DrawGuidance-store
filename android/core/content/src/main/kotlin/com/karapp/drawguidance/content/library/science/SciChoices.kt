package com.karapp.drawguidance.content.library.science

/** v64 K13 yeni şekillerin seçenek ve uyarı kimliği → Türkçe metni (uygulama `i18n` tablosundan çevirir). */
object SciChoices {
    val names: Map<String, String> = mapOf(
        "lever_1" to "Destek ortada", "lever_2" to "Yük ortada", "lever_3" to "Kuvvet ortada", "series" to "Seri", "parallel" to "Paralel",
        "gear_teeth" to "Dişli", "gear_belt" to "Düz kayış", "gear_cross" to "Çapraz kayış",
        "vessel_straight" to "Düz kap", "vessel_wide" to "Yukarı genişleyen kap", "vessel_narrow" to "Yukarı daralan kap", "brick_flat" to "Yatık", "brick_side" to "Dik",
        "exp_length" to "Boyca", "exp_area" to "Yüzeyce", "exp_volume" to "Hacimce", "heat_conduction" to "İletim", "heat_convection" to "Konveksiyon", "heat_radiation" to "Işıma",
        "pv_isothermal" to "Sabit sıcaklık", "pv_isobaric" to "Sabit basınç", "pv_isochoric" to "Sabit hacim", "pv_adiabatic" to "Isı alışverişsiz",
        "ckt_bridge" to "Wheatstone köprüsü", "ckt_divider" to "Gerilim bölücü", "rc_charge" to "Dolma", "rc_discharge" to "Boşalma", "rect_half" to "Yarım dalga", "rect_full" to "Tam dalga (köprü)",
        "gate_and" to "VE", "gate_or" to "VEYA", "gate_not" to "DEĞİL", "gate_nand" to "VE DEĞİL", "gate_nor" to "VEYA DEĞİL", "gate_xor" to "ÖZEL VEYA", "bit_a" to "A = 1", "bit_b" to "B = 1",
        "wire_straight" to "Düz tel", "wire_loop" to "Halka", "wire_coil" to "Akım makarası", "lor_charge" to "Hareketli yük", "lor_wire" to "Akım geçen tel", "gen_generator" to "Jeneratör", "gen_motor" to "Motor",
        "show_equi" to "Eş potansiyel çizgiler", "es_induce" to "Etki ile", "es_touch" to "Dokunma ile", "es_ground" to "Topraklama", "rod_negative" to "Eksi yüklü çubuk", "rod_positive" to "Artı yüklü çubuk", "cage_off" to "Kafesi kaldır",
        "str_fixed" to "İki ucu bağlı tel", "pipe_open" to "İki ucu açık boru", "pipe_closed" to "Bir ucu kapalı boru", "rip_refract" to "Kırılma", "rip_reflect" to "Yansıma", "slit_double" to "Çift yarık", "slit_single" to "Tek yarık",
        "mir_concave" to "Çukur ayna", "mir_convex" to "Tümsek ayna", "eye_normal" to "Kusursuz göz", "eye_myopia" to "Miyop", "eye_hyperopia" to "Hipermetrop", "eye_glasses" to "Gözlüklü",
        "mix_light" to "Işık (toplamsal)", "mix_paint" to "Boya (çıkarmalı)", "mix_a_off" to "1. rengi kapat", "mix_b_off" to "2. rengi kapat", "mix_c_off" to "3. rengi kapat",
        "no_paper" to "Kâğıdı kaldır", "no_alu" to "Alüminyumu kaldır", "no_lead" to "Kurşunu kaldır", "hide_reading" to "Değeri gizle", "met_volt" to "Voltmetre", "met_amp" to "Ampermetre",
        "salt_kno3" to "Potasyum nitrat (KNO₃)", "salt_nacl" to "Yemek tuzu (NaCl)", "salt_kcl" to "Potasyum klorür (KCl)", "salt_co2" to "Karbondioksit gazı (CO₂)",
        "sep_filter" to "Süzme", "sep_magnet" to "Mıknatısla ayırma", "sep_funnel" to "Ayırma hunisi", "sep_evaporate" to "Buharlaştırma", "sep_chroma" to "Kromatografi",
        "bond_ionic" to "İyonik", "bond_covalent" to "Apolar kovalent", "bond_polar" to "Polar kovalent", "bond_metallic" to "Metalik", "bond_hydrogen" to "Hidrojen bağı", "bond_dipole" to "Dipol–dipol", "bond_london" to "London kuvvetleri",
        "rx_synth" to "Sentez", "rx_decomp" to "Analiz (ayrışma)", "rx_single" to "Tekli yer değiştirme", "rx_double" to "İkili yer değiştirme (çökelme)", "rx_burn" to "Yanma", "rx_neutral" to "Nötrleşme", "with_catalyst" to "Katalizörlü",
        "rate_time" to "Derişim–zaman", "rate_conc" to "Hız–derişim", "rate_temp" to "Hız sabiti–sıcaklık", "wrong_orientation" to "Yanlış yönelme",
        "eq_add_n2" to "N₂ ekle", "eq_add_nh3" to "NH₃ ekle", "eq_heat" to "Isıt", "eq_cool" to "Soğut", "eq_compress" to "Hacmi küçült", "eq_expand" to "Hacmi büyüt", "eq_catalyst" to "Katalizör ekle",
        "acid_strong" to "Kuvvetli asit", "acid_weak" to "Zayıf asit", "ind_universal" to "Evrensel indikatör", "ind_litmus" to "Turnusol", "ind_methyl" to "Metil oranj", "ind_phenol" to "Fenolftalein",
        "metal_zn" to "Çinko (Zn)", "metal_cu" to "Bakır (Cu)", "metal_ag" to "Gümüş (Ag)", "metal_fe" to "Demir (Fe)", "metal_mg" to "Magnezyum (Mg)", "metal_al" to "Alüminyum (Al)", "metal_ni" to "Nikel (Ni)", "metal_pb" to "Kurşun (Pb)",
        "el_water" to "Su", "el_nacl" to "Erimiş NaCl", "el_cuso4" to "CuSO₄ çözeltisi", "no_water" to "Susuz ortam", "no_oxygen" to "Oksijensiz ortam", "zinc_coat" to "Çinko kaplı",
        "gas_boyle" to "Boyle (sabit sıcaklık)", "gas_charles" to "Charles (sabit basınç)", "gas_gaylussac" to "Gay-Lussac (sabit hacim)", "mix_dalton" to "Kısmi basınç", "mix_graham" to "Difüzyon",
        "poly_pe" to "Eten (polietilen)", "poly_pvc" to "Vinil klorür (PVC)", "poly_pp" to "Propen (polipropilen)", "poly_ptfe" to "Tetrafloroeten (teflon)",
        "vs_cylinder" to "Dereceli silindir", "vs_beaker" to "Beher", "vs_flask" to "Erlenmayer", "vs_tube" to "Deney tüpü", "vs_volumetric" to "Balon joje", "vs_burette" to "Büret", "liq_blue" to "Mavi", "liq_red" to "Kırmızı", "liq_green" to "Yeşil", "liq_yellow" to "Sarı", "liq_none" to "Renksiz", "heating" to "Isıtılıyor",
    )
    /** Çizimi engellemeyen uyarılar. */
    val notes: Map<String, String> = mapOf(
        "NO_COLLISION" to "Bu hızlarla cisimler çarpışmaz: 1. cisim 2. cisme yetişemiyor.",
        "LEVER_ARMS" to "Bu kaldıraç türünde kolların sırası böyle olamaz: yük ortadaysa kuvvet kolu, kuvvet ortadaysa yük kolu daha uzundur.",
        "TOO_LOW" to "Cisim ikinci tepeyi aşamaz: kalan enerji o yüksekliğe yetmiyor.",
        "HEAVY_ON_TOP" to "Üstteki sıvı daha yoğun: gerçekte dibe çöker, sıvılar yer değiştirir.",
        "NET_SYNTAX" to "Devre okunamadı. Örnek yazım: 4 + (6 // 12). + seri, // paralel bağlar; en çok 9 direnç, hepsi sıfırdan büyük.",
        "FUSE_BLOWN" to "Toplam akım sigortanın sınırını aşıyor: sigorta atar.",
        "SHOCK_WAVE" to "Kaynak sesten hızlı: dalgalar üst üste binip şok dalgası (koni) oluşturur.",
        "IMAGE_INFINITE" to "Cisim odakta: yansıyan ışınlar paraleldir, görüntü sonsuzda oluşur.",
        "FIBER_LEAK" to "Işın kılıfa kritik açıdan küçük açıyla geliyor: tam yansıma olmaz, ışık dışarı kaçar.",
        "BELOW_THRESHOLD" to "Foton enerjisi bağlanma enerjisinden küçük: elektron sökülmez.",
        "OUT_OF_RANGE_TOOL" to "Değer aletin ölçeğini aşıyor; daha büyük ölçekli alet kullanın.",
        "BOIL_BELOW_MELT" to "Kaynama noktası erime noktasından büyük olmalı.",
        "EA_BELOW_DH" to "Endotermik tepkimede aktivasyon enerjisi en az tepkime entalpisi kadardır; çizimde o değer kullanıldı.",
        "BUFFER_EXCEEDED" to "Eklenen miktar tamponun kapasitesini aşıyor: pH artık korunmaz.",
        "SAME_ELECTRODE" to "İki yarı hücre aynı: gerilim oluşmaz. Farklı metal ya da farklı derişim seçin.",
        "OVERFLOW" to "Sıvının hacmi kabın hacminden büyük: taşar.",
        "COLD_HOTTER" to "Soğuk kaynak sıcak kaynaktan daha sıcak olamaz; bu değerlerle makine iş yapmaz.",
    )
}
