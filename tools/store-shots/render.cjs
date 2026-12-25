// v64 mağaza görselleri: ham ekran görüntüleri (V64StoreShotsTest ve ios-shots.yml) + texts.json → App Store ve Google Play
// boyutlarında PNG. Kullanım: node render.cjs <ham klasör> <çıktı klasörü> [diller] [türler: shots,header,search,feature]
// Ham dosya adı: <dil>-<cihaz>-<sahne>.png; cihaz: phone, tablet (Android), iphone, ipad.
const fs = require("fs");
const path = require("path");
const { pathToFileURL } = require("url");
const { chromium } = require("playwright");

const [raw, out, langArg, kindArg] = process.argv.slice(2);
const T = JSON.parse(fs.readFileSync(path.join(__dirname, "texts.json"), "utf8"));
const LANGS = (langArg || "tr,en,ar,hi,ru,zh,ja,ko,kk,pa").split(",");
const KINDS = (kindArg || "shots,header,search,feature").split(",");

// [klasör, ön ek, genişlik, yükseklik, cihaz]
const TARGETS = [
  ["google-play/telefon", "telefon", 1080, 1920, "phone"],
  ["google-play/tablet-7", "tablet7", 1200, 1920, "tablet"],
  ["google-play/tablet-10", "tablet10", 1600, 2560, "tablet"],
  ["app-store/iphone-6.9", "iphone69", 1320, 2868, "iphone"],
  ["app-store/iphone-6.3", "iphone63", 1206, 2622, "iphone"], // App Store Connect 6.1" / 6.3" alanı
  ["app-store/ipad-13", "ipad13", 2064, 2752, "ipad"],
];
// Sahnenin zemin gradyanı, çizimin kendi renklerinden
const PALETTE = { "vektor-1": ["#2A1B5E", "#B4488A"], "vektor-2": ["#14507E", "#5FB4DE"], "sanat-1": ["#111A4A", "#8A4B95"], "sanat-2": ["#17503A", "#79B35F"] };
const FONT = { ar: "Noto Sans Arabic", hi: "Noto Sans Devanagari", zh: "Noto Sans SC", ja: "Noto Sans JP", ko: "Noto Sans KR", pa: "Noto Nastaliq Urdu" };
// Uygulamada Pencapça arayüz yok: ekranlar İngilizce
const shotLang = (l, dev) => (l === "pa" ? "en" : l === "zh" && (dev === "iphone" || dev === "ipad") ? "zh-Hans" : l);
const RTL = new Set(["ar", "pa"]); // sağdan sola: geniş görsellerde yazı sağda, cihazlar solda
const url = (l, dev, scene) => {
  const f = path.join(raw, `${shotLang(l, dev)}-${dev}-${scene}.png`);
  if (!fs.existsSync(f)) throw new Error("eksik: " + f);
  return pathToFileURL(f).href;
};
const esc = (s) => s.replace(/&/g, "&amp;").replace(/</g, "&lt;");

const base = (l) => `*{box-sizing:border-box;margin:0;padding:0}html{overflow:hidden;direction:${RTL.has(l) ? "rtl" : "ltr"}}
body{font-family:"${FONT[l] || "Noto Sans"}","Noto Sans",sans-serif;color:#fff;overflow:hidden;width:100vw;height:100vh;position:relative}
.cjk{word-break:keep-all;line-break:strict}
.dev{position:absolute;background:#14151B;direction:ltr}.dev .s{position:absolute;overflow:hidden;background:#E3E7F1}.dev img{display:block;width:100%}
.isl{position:absolute;background:#000;left:50%;transform:translateX(-50%)}`;

/** Cihaz çerçevesi: [w] ekran genişliği. */
function device(src, dev, w, ratio, css = "") {
  const phone = dev === "phone" || dev === "iphone";
  const b = Math.round(w * (phone ? 0.026 : 0.02));
  const r = w * (dev === "iphone" ? 0.14 : dev === "phone" ? 0.085 : 0.035);
  const h = Math.round(w * ratio);
  const island = dev === "iphone" ? `<div class="isl" style="top:${w * 0.028}px;width:${w * 0.285}px;height:${w * 0.084}px;border-radius:${w}px"></div>` : "";
  return `<div class="dev" style="width:${w + 2 * b}px;height:${h + 2 * b}px;border-radius:${r + b}px;box-shadow:0 ${w * 0.03}px ${w * 0.09}px rgba(8,6,30,.42),inset 0 0 0 ${Math.max(1, w * 0.003)}px #3b3d49;${css}"><div class="s" style="inset:${b}px;border-radius:${r}px"><img src="${src}">${island}</div></div>`;
}
const RATIO = { phone: 2556 / 1179, tablet: 2388 / 1668, iphone: 2868 / 1320, ipad: 2752 / 2064 };

function shot(l, scene, W, H, dev) {
  const [title, sub] = T.scenes[scene][l];
  const [a, b] = PALETTE[scene];
  const u = Math.min(W, H * 0.6);
  const n = l === "pa";
  return `<style>${base(l)}body{background:linear-gradient(180deg,${a},${b})}
.t{position:absolute;inset:${H * 0.05}px ${W * 0.06}px auto;text-align:center}
h1{font-size:${u * (n ? 0.078 : 0.086)}px;font-weight:700;line-height:${n ? 1.75 : l === "ar" ? 1.4 : 1.2};text-wrap:balance}
p{font-size:${u * (n ? 0.04 : 0.043)}px;line-height:${n ? 1.9 : l === "ar" ? 1.6 : 1.4};margin-top:${u * (n ? 0 : 0.014)}px;opacity:.94;text-wrap:balance}</style>
<div class="t cjk"><h1>${esc(title)}</h1><p>${esc(sub)}</p></div><div id="d">${device(url(l, dev, scene), dev, 1000, RATIO[dev])}</div>
<script>const y0=document.querySelector(".t").getBoundingClientRect().bottom+${H * 0.03},d=document.querySelector(".dev"),W=${W},H=${H};
// Cihaz genişliğe sığar; alt kenardan en çok %7 taşar
const k=Math.min(W*0.88/d.offsetWidth,(H*1.07-y0)/d.offsetHeight);d.style.transformOrigin="0 0";d.style.transform="scale("+k+")";d.style.left=(W-d.offsetWidth*k)/2+"px";d.style.top=y0+"px"</script>`;
}

/** Geniş görseller: çizimin gece göğü zemininde uygulamanın modları (üst görsel, arama sonucu, özellik grafiği). */
function wide(l, kind, W, H, dev) {
  const n = l === "pa", a = l === "ar", rtl = RTL.has(l);
  const lines = T.headline[l].split("\n");
  const S = { header: { t: 0.098, m: 0.034 }, search: { t: 0.072, m: 0.026 }, feature: { t: 0.106, m: 0.044 } }[kind];
  const sky = `linear-gradient(180deg,#0B1238 0%,#2A2464 34%,#5D367F 66%,#A44F7F 100%)`;
  let seed = 7;
  const rnd = () => ((seed = (seed * 16807) % 2147483647) / 2147483647);
  const stars = Array.from({ length: 90 }, () => `<circle cx="${rnd() * W}" cy="${rnd() * H * 0.62}" r="${H * (0.0007 + rnd() * 0.0013)}" opacity="${0.25 + rnd() * 0.6}"/>`).join("");
  const P = (scene, w, x, y, rot, z) => device(url(l, dev, scene), dev, w, RATIO[dev], `${rtl ? "right" : "left"}:${x}px;top:${y}px;transform:rotate(${rtl ? -rot : rot}deg);z-index:${z};`);
  let phones, text;
  if (kind === "header") {
    const w = H * 0.405;
    phones = P("cocuk", w, W * 0.803, H * 0.29, 7, 1) + P("not", w, W * 0.684, H * 0.205, 3.5, 2) + P("sanat-1", w, W * 0.545, H * 0.13, 0, 5) + P("cizgi-roman", w, W * 0.404, H * 0.205, -3.5, 2);
    text = `inset-inline-start:${W * 0.055}px;width:${W * 0.325}px;top:0;height:100%;justify-content:center`;
  } else if (kind === "search") {
    const w = W * 0.205;
    phones = P("cocuk", w, W * 0.782, H * 0.46, 7, 1) + P("not", w, W * 0.592, H * 0.395, 3.5, 2) + P("sanat-1", w, W * 0.3925, H * 0.35, 0, 5) + P("cizgi-roman", w, W * 0.193, H * 0.395, -3.5, 2) + P("vektor-1", w, W * 0.003, H * 0.46, -7, 1);
    text = `inset-inline:${W * 0.05}px;top:${H * 0.055}px;align-items:center;text-align:center`;
  } else {
    const w = H * 0.4;
    phones = P("not", w, W * 0.775, H * 0.24, 6, 1) + P("cizgi-roman", w, W * 0.515, H * 0.24, -6, 1) + P("sanat-1", w, W * 0.643, H * 0.14, 0, 5);
    text = `inset-inline-start:${W * 0.05}px;width:${W * 0.43}px;top:0;height:100%;justify-content:center`;
  }
  return `<style>${base(l)}body{background:${sky}}svg{position:absolute;inset:0}
.x{position:absolute;display:flex;flex-direction:column;${text};z-index:9}
h1{font-size:${H * S.t * (n ? 0.8 : 1)}px;font-weight:800;line-height:${n ? 1.85 : a ? 1.45 : 1.16};letter-spacing:${["tr", "en", "ru", "kk"].includes(l) ? "-.018em" : "0"}}
p{font-size:${H * S.m * (n ? 0.95 : 1)}px;line-height:${n ? 2 : a ? 1.65 : 1.45};margin-top:${H * (n ? 0.01 : 0.03)}px;color:#E8DDF6;text-wrap:balance}
h1 span{display:block}span{white-space:nowrap}</style>
<svg width="${W}" height="${H}" fill="#fff">${stars}</svg>${phones}
<div class="x cjk"><h1>${lines.map((s) => `<span>${esc(s)}</span>`).join("")}</h1><p>${T.modes[l].split(" · ").map((m) => `<span>${esc(m)}</span>`).join(" · ")}</p></div>
<script>const h=document.querySelector("h1"),max=document.querySelector(".x").clientWidth;let s=parseFloat(getComputedStyle(h).fontSize);
const wide=()=>Math.max(...[...h.children].map((e)=>{const r=document.createRange();r.selectNodeContents(e);return r.getBoundingClientRect().width}));
while(wide()>max&&s>10)h.style.fontSize=(s*=.97)+"px"</script>`;
}

(async () => {
  const browser = await chromium.launch({ args: ["--no-sandbox", "--allow-file-access-from-files"], ...(process.env.CHROME && { executablePath: process.env.CHROME }) });
  const page = await browser.newPage();
  const tmp = path.join(out, ".sayfa.html");
  let made = 0;
  const draw = async (html, W, H, file) => {
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(tmp, `<!doctype html><meta charset="utf-8">${html}`);
    await page.setViewportSize({ width: W, height: H });
    await page.goto(pathToFileURL(tmp).href);
    await page.evaluate(() => Promise.all([document.fonts.ready, ...[...document.images].map((i) => i.decode())]));
    await page.screenshot({ path: file });
    made++;
  };
  fs.mkdirSync(out, { recursive: true });
  for (const l of LANGS) {
    if (KINDS.includes("shots")) for (const [dir, prefix, W, H, dev] of TARGETS) {
      if (process.env.DEVICES && !process.env.DEVICES.split(",").includes(dev)) continue;
      let i = 0;
      for (const scene of Object.keys(PALETTE)) await draw(shot(l, scene, W, H, dev), W, H, path.join(out, dir, l, `${prefix}-${String(++i).padStart(2, "0")}-${scene}.png`));
    }
    const ios = process.env.WIDE_DEVICE || "iphone";
    if (KINDS.includes("header")) await draw(wide(l, "header", 3840, 1646, ios), 3840, 1646, path.join(out, "app-store/ust-gorsel", `ust-gorsel-${l}-3840x1646.png`));
    if (KINDS.includes("search")) await draw(wide(l, "search", 3840, 2560, ios), 3840, 2560, path.join(out, "app-store/arama-sonucu", `arama-sonucu-${l}-3840x2560.png`));
    if (KINDS.includes("feature")) await draw(wide(l, "feature", 1024, 500, "phone"), 1024, 500, path.join(out, "google-play/ozellik-grafigi", `ozellik-grafigi-${l}-1024x500.png`));
  }
  fs.unlinkSync(tmp);
  await browser.close();
  console.log("yazıldı:", made);
})();
