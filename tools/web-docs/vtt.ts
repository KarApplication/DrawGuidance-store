// Sitenin altyazıları dosyaya: node --experimental-strip-types vtt.ts <web klasörü> <çıktı klasörü> [video,…]
import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { pathToFileURL } from "node:url";
const [web, out, only] = process.argv.slice(2);
const { captions } = await import(pathToFileURL(`${web}/src/lib/docs.ts`).href);
const data = JSON.parse(readFileSync(`${web}/src/content/docs/docs.json`, "utf8"));
mkdirSync(out, { recursive: true });
for (const c of data.categories) for (const e of c.examples) if (!only || only.split(",").includes(e.video)) for (const l of ["tr", "en", "zh", "ja", "ko", "ru", "ar", "hi"]) writeFileSync(`${out}/${l}-${e.video}.vtt`, captions(e, l));
