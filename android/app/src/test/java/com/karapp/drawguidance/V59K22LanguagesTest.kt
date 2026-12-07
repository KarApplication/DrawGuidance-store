package com.karapp.drawguidance

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.i18n.AppLanguage
import com.karapp.drawguidance.i18n.LanguagePacks
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** v59 K22 (C17) dil denetimleri: anahtarlar, yer tutucular, dil işareti, dil bölmesi, mağaza dilleri kataloğu. */
class V59K22LanguagesTest {
    private val res = File("src/main/res")
    private val root = File("../..")
    private val ph = Regex("%(?:\\d+\\$)?[sdf@]|%%|\\{\\d+\\}")

    private fun dirOf(code: String) = if (code == "tr") "values" else "values-$code"

    private fun strings(dir: String): Map<String, String> {
        val out = HashMap<String, String>()
        File(res, dir).listFiles { f -> f.name.startsWith("strings") && f.name.endsWith(".xml") }.orEmpty().forEach { f ->
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f)
            val nodes = doc.documentElement.getElementsByTagName("string")
            for (i in 0 until nodes.length) {
                val e = nodes.item(i) as Element
                if (e.getAttribute("translatable") == "false") continue
                out[e.getAttribute("name")] = e.textContent
            }
        }
        return out
    }

    private fun placeholders(s: String) = ph.findAll(s).map { it.value }.sorted().toList()

    @Test
    fun everyShippedLanguageHasAllKeysAndSamePlaceholders() {
        val base = strings("values")
        val en = strings("values-en")
        assertTrue(base.size > 4000)
        for (lang in AppLanguage.entries) {
            val have = strings(dirOf(lang.code))
            val missing = base.keys.filterNot { it in have }
            assertTrue("${lang.code}: eksik ${missing.size} anahtar, ör. ${missing.take(5)}", missing.isEmpty())
            val wrong = base.keys.filter { k ->
                val ref = if (lang == AppLanguage.EN || lang == AppLanguage.TR) base.getValue(k) else en[k] ?: base.getValue(k)
                placeholders(have.getValue(k)) != placeholders(ref)
            }
            assertTrue("${lang.code}: yer tutucusu farklı ${wrong.take(5)}", wrong.isEmpty())
            // Dil paketinin cihazda olup olmadığını gösteren işaret metni dilin kodu
            assertEquals(lang.code, have["v59_lang_marker"])
        }
    }

    @Test
    fun languageSplitIsOnAndCatalogCoversStores() {
        val gradle = File("build.gradle.kts").readText()
        assertTrue(gradle.contains("bundle { language { enableSplit = true } }"))
        assertTrue(gradle.contains("com.google.android.play:feature-delivery-ktx"))
        val codes = Json.parseToJsonElement(File(root, "tools/i18n/store-languages.json").readText()).jsonObject.getValue("languages").jsonArray.map { it.jsonObject }
        fun code(o: kotlinx.serialization.json.JsonObject) = o.getValue("code").jsonPrimitive.content
        fun phase(o: kotlinx.serialization.json.JsonObject) = o.getValue("phase").jsonPrimitive.int
        fun has(o: kotlinx.serialization.json.JsonObject, k: String) = o[k] != null && o[k] != JsonNull
        assertEquals(codes.size, codes.map(::code).toSet().size)
        assertTrue(codes.size >= 75)
        // Uygulamadaki diller katalogda "faz 0"
        AppLanguage.entries.forEach { l -> assertTrue(l.code, codes.any { code(it) == l.code && phase(it) == 0 }) }
        // Sağdan sola diller işaretli; her dil en az bir mağazada
        val rtl = codes.filter { it.getValue("rtl").jsonPrimitive.boolean }.map(::code).toSet()
        assertEquals(setOf("ar", "he", "fa", "ur"), rtl)
        assertTrue(codes.all { has(it, "play") || has(it, "appStore") })
        // App Store'un 50 dilinin karşılığı var
        assertTrue(codes.count { has(it, "appStore") } >= 50)
        // İlk faz ~20 dil
        assertTrue(codes.count { phase(it) == 1 } in 18..25)
    }
}

/** v59 K22 dil paketi denetimi: bütün dilleri içeren derlemede (testler, test APK'sı) bütün diller kurulu sayılır. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestDrawGuidanceApp::class)
class V59K22LanguagePacksTest {
    @After fun tearDown() = stopKoin()

    @Test
    fun allBundledLanguagesAreInstalled() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        AppLanguage.entries.forEach { assertTrue(it.code, LanguagePacks.installed(context, it)) }
    }
}
