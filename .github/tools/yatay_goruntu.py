#!/usr/bin/env python3
"""Android emülatöründe uygulamayı yatay ekranda gezip ekran görüntüsü ve arayüz dökümü (XML) alır.

Kullanım: yatay_goruntu.py <apk> <çıktı klasörü>
Masaüstü (Windows) prototipi için mobil yatay tasarımı incelemek amacıyla yazıldı; uygulama koduna dokunmaz.
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

APK, OUT = sys.argv[1], sys.argv[2]
PKG = "com.karapp.drawguidance"
os.makedirs(OUT, exist_ok=True)
LOG = open(os.path.join(OUT, "akis.log"), "w", encoding="utf-8")
counter = [0]


def log(msg):
    print(msg, flush=True)
    LOG.write(msg + "\n")
    LOG.flush()


def adb(*args, check=False, timeout=60):
    r = subprocess.run(["adb", *args], capture_output=True, timeout=timeout)
    if check and r.returncode != 0:
        log("adb hata: %s %s" % (args, r.stderr.decode(errors="ignore")))
    return r


def sh(cmd, timeout=60):
    return adb("shell", cmd, timeout=timeout).stdout.decode(errors="ignore")


def dump():
    for _ in range(4):
        r = adb("exec-out", "uiautomator", "dump", "/dev/tty", timeout=40)
        s = r.stdout.decode("utf-8", errors="ignore")
        i = s.find("<?xml")
        j = s.rfind("</hierarchy>")
        if i >= 0 and j > i:
            return s[i : j + len("</hierarchy>")]
        time.sleep(1.5)
    return ""


def nodes(xml):
    out = []
    if not xml:
        return out
    try:
        root = ET.fromstring(xml)
    except ET.ParseError:
        return out
    for n in root.iter("node"):
        b = re.findall(r"\d+", n.get("bounds", ""))
        if len(b) != 4:
            continue
        x1, y1, x2, y2 = map(int, b)
        out.append({
            "text": n.get("text", "") or "",
            "desc": n.get("content-desc", "") or "",
            "click": n.get("clickable") == "true",
            "cx": (x1 + x2) // 2,
            "cy": (y1 + y2) // 2,
            "w": x2 - x1,
            "h": y2 - y1,
        })
    return out


def shot(name, scroll_pages=0):
    counter[0] += 1
    base = "%02d_%s" % (counter[0], name)
    time.sleep(1.2)
    png = adb("exec-out", "screencap", "-p", timeout=60).stdout
    open(os.path.join(OUT, base + ".png"), "wb").write(png)
    open(os.path.join(OUT, base + ".xml"), "w", encoding="utf-8").write(dump())
    log("görüntü: " + base)
    for p in range(scroll_pages):
        swipe_up()
        time.sleep(1.0)
        png = adb("exec-out", "screencap", "-p").stdout
        open(os.path.join(OUT, "%s_kaydir%d.png" % (base, p + 1)), "wb").write(png)
        open(os.path.join(OUT, "%s_kaydir%d.xml" % (base, p + 1)), "w", encoding="utf-8").write(dump())


def size():
    m = re.search(r"(\d+)x(\d+)", sh("wm size"))
    w, h = (int(m.group(1)), int(m.group(2))) if m else (1080, 2400)
    return max(w, h), min(w, h)  # yatay


def swipe_up():
    w, h = size()
    adb("shell", "input", "swipe", str(w // 2), str(int(h * 0.78)), str(w // 2), str(int(h * 0.28)), "350")


def swipe_down_top():
    w, h = size()
    for _ in range(4):
        adb("shell", "input", "swipe", str(w // 2), str(int(h * 0.3)), str(w // 2), str(int(h * 0.85)), "250")


def find(labels, exact=True, xml=None):
    ns = nodes(xml if xml is not None else dump())
    for lab in labels:
        for n in ns:
            t, d = n["text"].strip(), n["desc"].strip()
            ok = (t == lab or d == lab) if exact else (lab.lower() in t.lower() or lab.lower() in d.lower())
            if ok and n["w"] > 0 and n["h"] > 0:
                return n
    return None


def tap(labels, exact=True, wait=1.5):
    if isinstance(labels, str):
        labels = [labels]
    n = find(labels, exact)
    if not n:
        log("bulunamadı: %s" % labels)
        return False
    adb("shell", "input", "tap", str(n["cx"]), str(n["cy"]))
    log("dokunuldu: %s (%d,%d)" % (n["text"] or n["desc"], n["cx"], n["cy"]))
    time.sleep(wait)
    return True


def back(wait=1.2):
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(wait)


DISMISS = ["Şimdi değil", "Daha sonra", "Sonra", "Atla", "Geç", "Kapat", "Tamam", "Anladım", "Hayır", "İptal",
           "Hayır, teşekkürler", "Devam et", "Kabul et", "İzin ver", "Allow", "OK"]
HOME_MARK = ["Yeni oluştur", "Basit çizim", "Gelişmiş çizim"]


def at_home():
    xml = dump()
    return find(HOME_MARK, xml=xml) is not None


def clear_popups(max_rounds=4):
    for _ in range(max_rounds):
        xml = dump()
        n = find(DISMISS, xml=xml)
        if not n:
            return
        adb("shell", "input", "tap", str(n["cx"]), str(n["cy"]))
        log("açılır pencere kapatıldı: %s" % (n["text"] or n["desc"]))
        time.sleep(1.2)


def go_home():
    for _ in range(6):
        if at_home():
            return True
        if tap(["Ana sayfa"], wait=1.5) and at_home():
            return True
        back()
        clear_popups(2)
    return at_home()


def main():
    adb("wait-for-device", timeout=300)
    # Türkçe, yatay, sabit yön
    adb("root", timeout=60)
    time.sleep(3)
    adb("wait-for-device", timeout=120)
    sh("setprop persist.sys.locale tr-TR")
    sh("settings put system accelerometer_rotation 0")
    sh("settings put system user_rotation 1")
    sh("stop")
    time.sleep(2)
    sh("start")
    for _ in range(90):
        if sh("getprop sys.boot_completed").strip() == "1":
            break
        time.sleep(2)
    time.sleep(8)
    sh("settings put system accelerometer_rotation 0")
    sh("settings put system user_rotation 1")
    sh("input keyevent 82")
    log("cihaz: " + sh("getprop ro.product.model").strip() + " / " + sh("wm size").strip() + " / " + sh("wm density").strip())

    r = adb("install", "-r", "-g", APK, timeout=300)
    log("kurulum: " + r.stdout.decode(errors="ignore").strip() + r.stderr.decode(errors="ignore").strip())
    sh("pm grant %s android.permission.POST_NOTIFICATIONS" % PKG)
    sh("monkey -p %s -c android.intent.category.LAUNCHER 1" % PKG)
    time.sleep(10)
    shot("acilis")
    for _ in range(6):
        if at_home():
            break
        clear_popups(1)
        time.sleep(2)
    clear_popups()
    shot("ana_sayfa", scroll_pages=2)
    swipe_down_top()

    # Yeni oluştur grupları
    if tap("Gelişmiş çizim"):
        shot("ana_sayfa_gelismis_liste", scroll_pages=1)
        swipe_down_top()
    if tap("Basit çizim"):
        shot("ana_sayfa_basit_liste", scroll_pages=1)
        swipe_down_top()
        tap("Basit çizim")  # kapat

    # Sol dikey menü (yatayda alt menünün yerini alır)
    for tab, name in [("Tuvallerim", "tuvallerim"), ("Kaydedilenler", "kaydedilenler"), ("3B Çizim", "3b_cizim_liste"),
                      ("Ayarlar", "ayarlar")]:
        if tap(tab, wait=2.0):
            clear_popups(2)
            shot(name, scroll_pages=3 if name == "ayarlar" else 1)
            swipe_down_top()
    go_home()

    # Tuval türleri: grup → tür → form → Oluştur → düzenleyici
    kinds = [
        ("Gelişmiş çizim", "Vektörel Çizim", "vektorel"),
        ("Gelişmiş çizim", "Çizgi roman", "cizgi_roman"),
        ("Basit çizim", "Çizim", "basit_cizim"),
        ("Basit çizim", "Çalışma / Not", "not_alma"),
        ("Basit çizim", "Çocuklar için çizim", "cocuk"),
    ]
    for group, kind, key in kinds:
        if not go_home():
            log("ana sayfaya dönülemedi")
        if not tap(group):
            continue
        n = find([kind])
        if not n:
            swipe_up()
            time.sleep(1)
        if not tap(kind, wait=2.0):
            continue
        shot(key + "_form", scroll_pages=1)
        if not tap(["Oluştur"], wait=4.0):
            swipe_up()
            tap(["Oluştur"], wait=4.0)
        shot(key + "_acilis")
        clear_popups(3)
        shot(key + "_duzenleyici")
        # Düzenleyicinin menüleri: her biri açılıp görüntülenir, sonra geri
        for label in ["Ekle", "Fırça Seç", "Fırça", "Renk", "Katmanlar", "Elemanlar", "Özellikler", "Seç", "Düzenle",
                      "Şekiller", "Diğer", "Daha fazla"]:
            if tap([label], wait=1.8):
                shot("%s_menu_%s" % (key, re.sub(r"\W+", "_", label.lower())))
                back()
                clear_popups(1)
        back()
        clear_popups(2)
        back()

    # 3B çizim
    go_home()
    if tap("Gelişmiş çizim"):
        if not find(["3B çizim oluştur"], exact=False):
            swipe_up()
        if tap(["3B"], exact=False, wait=2.0):
            shot("3b_ad_penceresi")
            tap(["Oluştur", "Başla", "Tamam"], wait=4.0)
            clear_popups(2)
            shot("3b_duzenleyici")
            for label in ["Ekle", "Fırça", "Katmanlar", "Diğer"]:
                if tap([label], wait=1.8):
                    shot("3b_menu_" + re.sub(r"\W+", "_", label.lower()))
                    back()
    log("bitti")


if __name__ == "__main__":
    try:
        main()
    finally:
        LOG.close()
