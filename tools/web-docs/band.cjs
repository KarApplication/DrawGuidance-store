// Videonun üstündeki araç şeridi (810×104): adım sırası ve adı, altında araçlar; kullanılan araç renkli. node band.cjs <liste.json>
const fs = require("fs"), path = require("path"), { chromium } = require("playwright");
const ICONS = process.env.DG_ICONS || "/tmp/ic/package/filled", FONTS = process.env.DG_FONTS || "/tmp/fonts";
const list = JSON.parse(fs.readFileSync(process.argv[2], "utf8"));
const esc = (s) => s.replace(/[&<>"]/g, (c) => `&#${c.charCodeAt(0)};`);
const icon = (n) => fs.readFileSync(path.join(ICONS, n + ".svg"), "utf8").replace("<svg", '<svg fill="currentColor"');
const face = (family, file, weight) => `@font-face{font-family:"${family}";font-weight:${weight};src:url(data:font/woff2;base64,${fs.readFileSync(file).toString("base64")})}`;
const dir = (f) => path.join(FONTS, fs.readdirSync(FONTS).find((x) => x.startsWith(`fontsource-noto-sans-${f}-`) && !x.endsWith(".tgz")), "package/files");
const css = [500, 700].map((w) => face("NA", `${dir("arabic")}/noto-sans-arabic-arabic-${w}-normal.woff2`, w) + face("ND", `${dir("devanagari")}/noto-sans-devanagari-devanagari-${w}-normal.woff2`, w)).join("") + `
*{box-sizing:border-box}body{margin:0;font-family:Inter,NA,ND,"Noto Sans CJK SC",sans-serif;background:#e3e8f1}:lang(ja){font-family:Inter,"Noto Sans CJK JP",sans-serif}:lang(ko){font-family:Inter,"Noto Sans CJK KR",sans-serif}
.b{width:810px;height:104px;padding:9px 22px 0;background:#e3e8f1;border-bottom:2px solid #cdd4e2;overflow:hidden}.t{font-weight:700;font-size:23px;line-height:34px;color:#1f2a44;white-space:nowrap}.t i{font-style:normal;color:#5a5bd8;margin-inline-end:10px}
.r{display:flex;gap:10px;width:max-content;transform-origin:left top;margin-top:4px}[dir=rtl] .r{transform-origin:right top}.p{display:flex;align-items:center;gap:7px;height:42px;padding:0 16px 0 12px;border-radius:21px;font-weight:500;font-size:20px;color:#5b6478;background:#d6dce8;white-space:nowrap}.p svg{width:24px;height:24px}.p.on{background:#5a5bd8;color:#fff;font-weight:700}`;
(async () => {
  const b = await chromium.launch({ executablePath: "/usr/bin/google-chrome", args: ["--no-sandbox"] }); const page = await b.newPage({ viewport: { width: 810, height: 104 }, deviceScaleFactor: Number(process.env.DG_SCALE || 1) });
  for (let k = 0; k < list.length; k += 60) {
    const part = list.slice(k, k + 60);
    await page.setContent(`<style>${css}</style>` + part.map((x, i) => `<div class="b" id="b${i}" lang="${x.lang}" dir="${x.lang === "ar" ? "rtl" : "ltr"}"><div class="t"><i>${x.n}/${x.of}</i>${esc(x.title)}</div><div class="r">${x.tools.map((t) => `<span class="p${t.on ? " on" : ""}">${icon(t.icon)}${esc(t.name)}</span>`).join("")}</div></div>`).join(""));
    await page.evaluate(async () => { await document.fonts.ready; for (const r of document.querySelectorAll(".r")) { const k = 766 / r.scrollWidth; if (k < 1) r.style.transform = `scale(${k})`; } });
    for (let i = 0; i < part.length; i++) await (await page.$(`#b${i}`)).screenshot({ path: part[i].file });
  }
  await b.close();
})();
