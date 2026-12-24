package com.karapp.drawguidance.data.library

import android.content.Context
import android.graphics.Bitmap
import com.karapp.drawguidance.content.model3d.Catalog3D
import com.karapp.drawguidance.content.model3d.Gltf3
import com.karapp.drawguidance.content.model3d.GltfImport
import com.karapp.drawguidance.content.model3d.Model3D
import com.karapp.drawguidance.content.model3d.Model3DStore
import com.karapp.drawguidance.content.model3d.RenderOptions
import com.karapp.drawguidance.content.model3d.Renderer
import com.karapp.drawguidance.content.model3d.Samples3D
import com.karapp.drawguidance.content.model3d.Sketch3Example
import com.karapp.drawguidance.content.model3d.Texture
import com.karapp.drawguidance.content.model3d.View3
import com.karapp.drawguidance.data.local.Model3DDao
import com.karapp.drawguidance.data.local.Model3DEntity
import com.karapp.drawguidance.data.local.Model3DInfo
import com.karapp.drawguidance.diagnostics.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * v56 3B Çizim: kayıtlar D3 v2 ([Model3DStore.encode]); eski GLB kayıtları bir kez çevrilir ([migrateToSketch]:
 * modelleme parçaları kilitli cisim olur), asıl GLB bir sürüm boyunca `models3d-backup/` altında saklanır.
 *
 * v23 "3B Şekillerim" deposu (`models3d`). v24: modeller GLB biçiminde ([Model3DStore]; glTF 2.0, düzenleme bilgileri
 * "extras"ta) ve küçük resimleriyle saklanır; eski (v23 "D3") kayıtlar ilk açılışta bir kez GLB'ye çevrilir. Dışa
 * aktarma dokuları gömülü GLB üretir; içe aktarma başka programların glTF/GLB dosyalarını ayrıntısını düşürerek alır
 * (dokular "İçe aktarılan" olarak saklanır). Hazır şekiller ([Catalog3D]) yeni kimlikle kopyalanarak açılır.
 */
class Model3DRepository(
    context: Context,
    private val dao: Model3DDao,
    private val textures: TextureRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + com.karapp.drawguidance.platform.crashGuard + Dispatchers.Default),
) {
    private val appContext = context.applicationContext
    private val prefs = context.applicationContext.getSharedPreferences("models3d", Context.MODE_PRIVATE)
    private val backupDir = java.io.File(context.applicationContext.filesDir, "models3d-backup")

    fun observe(): Flow<List<Model3DInfo>> = dao.observeInfo().map { list ->
        list.map { if (it.source == Model3DEntity.SAMPLE) Model3DInfo(it.id, sampleName(it.id, it.name), it.thumb, it.createdAt, it.updatedAt, it.source) else it }
    }

    private val sampleNames = java.util.concurrent.ConcurrentHashMap<Int, Set<String>>()

    /**
     * v57 madde 2: örnek 3B çizimin adı eklendiği dilde kaydedilir; kullanıcı adı değiştirmediyse (kayıtlı ad örneğin
     * herhangi bir dildeki adıysa) ayarlardan seçilen dildeki adı gösterilir.
     */
    fun sampleName(id: String, stored: String): String {
        if (id != Sketch3Example.ID) return stored
        val res = appContext.resources
        val resId = res.getIdentifier(Sketch3Example.NAME_KEY, "string", appContext.packageName)
        if (resId == 0) return stored
        val known = sampleNames.getOrPut(resId) {
            com.karapp.drawguidance.i18n.AppLanguage.entries.mapNotNull { lang -> runCatching { localized(resId, lang.locale) }.getOrNull() }.toSet() + id
        }
        if (stored !in known) return stored
        return runCatching { localized(resId, com.karapp.drawguidance.i18n.LanguageManager.current(appContext).locale) }.getOrDefault(stored)
    }

    private fun localized(resId: Int, locale: java.util.Locale): String {
        val config = android.content.res.Configuration(appContext.resources.configuration)
        config.setLocale(locale)
        return appContext.createConfigurationContext(config).resources.getString(resId)
    }

    /** v59 C7 örnek çizimin modeli: adı ve katman adları uygulamada seçili dilde. */
    fun exampleModel(): Model3D {
        val res = appContext.resources
        val locale = runCatching { com.karapp.drawguidance.i18n.LanguageManager.current(appContext).locale }.getOrNull()
        fun str(key: String, fallback: String): String =
            res.getIdentifier(key, "string", appContext.packageName).takeIf { it != 0 }
                ?.let { id -> locale?.let { runCatching { localized(id, it) }.getOrNull() } ?: res.getString(id) } ?: fallback
        return Sketch3Example.model(
            str(Sketch3Example.NAME_KEY, Sketch3Example.ID),
            Sketch3Example.LAYERS.associateWith { str("v59_ex_layer_$it", Sketch3Example.LAYER_NAMES[it] ?: it) },
        )
    }

    fun warmUp() {
        scope.launch {
            runCatching { migrateToSketch() }.onFailure { AppLog.e("Model3D", "3B modeller 3B Çizim biçimine çevrilemedi", it) }
            runCatching {
                // v59 C7: eski örnekler (v56 manzaralar, eski 3B şekil örnekleri) silinir; yerine tek örnek çizim
                // ("Büyü köşesi"). Kullanıcının örnekten kaydettiği çizimler (kendi kimliğiyle) kalır.
                if (prefs.getInt(SAMPLES_KEY, 0) >= SAMPLES_VERSION) return@runCatching
                val existing = dao.idsBySource(Model3DEntity.SAMPLE).toSet()
                val stale = (existing + Samples3D.all.map { it.id }).filter { it != Sketch3Example.ID }
                if (stale.isNotEmpty()) dao.delete(stale.distinct())
                val now = System.currentTimeMillis()
                upsert(exampleModel(), Model3DEntity.SAMPLE, now, now)
                prefs.edit().putInt(SAMPLES_KEY, SAMPLES_VERSION).apply()
            }.onFailure { AppLog.e("Model3D", "Örnek modeller eklenemedi", it) }
        }
    }

    /**
     * v56: eski (GLB ya da D3 v1) kayıtları bir kez D3 v2'ye çevirir; parçalar kilitli cisim olur. Asıl veri
     * `models3d-backup/<kimlik>.glb` olarak saklanır (zaman ve küçük resim korunur).
     */
    suspend fun migrateToSketch() {
        if (prefs.getInt(FORMAT_KEY, 0) >= FORMAT_SKETCH) return
        var converted = 0
        for (id in dao.allIds()) {
            val row = dao.get(id) ?: continue
            if (!Model3DStore.isLegacy(row.data)) continue
            val model = runCatching { Model3DStore.decode(row.data) }.getOrNull() ?: continue
            runCatching { backupDir.mkdirs(); java.io.File(backupDir, "${row.id.replace(Regex("[^A-Za-z0-9._-]"), "_")}.glb").writeBytes(row.data) }
            dao.updateData(id, Model3DStore.encode(Model3DStore.fromLegacy(model).copy(id = row.id, name = row.name)))
            converted++
        }
        prefs.edit().putInt(FORMAT_KEY, FORMAT_SKETCH).apply()
        if (converted > 0) AppLog.i("Model3D", "$converted 3B model 3B Çizim biçimine çevrildi")
    }

    suspend fun load(id: String): Model3D? = withContext(Dispatchers.IO) {
        dao.get(id)?.let { row ->
            runCatching { Model3DStore.decode(row.data) }.getOrNull()
                ?.let { if (Model3DStore.isLegacy(row.data)) Model3DStore.fromLegacy(it) else it }
                ?.copy(id = row.id, name = if (row.source == Model3DEntity.SAMPLE) sampleName(row.id, row.name) else row.name)
        }
    }

    /** Modelin kayıtlı verisi (D3 v2). */
    suspend fun bytes(id: String): ByteArray? = withContext(Dispatchers.IO) { dao.get(id)?.data }

    /** Modeli kaydeder (yoksa ekler); kimliği döner. */
    suspend fun save(model: Model3D): String = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val old = dao.get(model.id)
        upsert(model, old?.source ?: Model3DEntity.USER, old?.createdAt ?: now, now)
        model.id
    }

    /** Yeni kimlikle kopya ("Farklı kaydet"). */
    suspend fun saveCopy(model: Model3D, name: String): Model3D {
        val copy = model.copy(id = UUID.randomUUID().toString(), name = name)
        save(copy)
        return copy
    }

    suspend fun rename(id: String, name: String) = dao.rename(id, name, System.currentTimeMillis())

    suspend fun delete(ids: List<String>) = dao.delete(ids)

    internal suspend fun upsert(model: Model3D, source: String, created: Long, updated: Long) {
        val data = Model3DStore.encode(model)
        val thumb = runCatching { thumbnail(model) }.getOrNull()
        dao.upsert(Model3DEntity(model.id, model.name, data, thumb, created, updated, source))
    }

    // ------------------------------------------------------------------------------------------ hazır şekiller

    /** Hazır şeklin yeni kimlikli kopyası (düzenleyicide yeni model olarak açılır; kaydedilince 3B Şekillerim'e). */
    fun fromCatalog(catalogId: String): Model3D? =
        Catalog3D.byId(catalogId)?.build()?.let { it.copy(id = UUID.randomUUID().toString()) }

    // ------------------------------------------------------------------------------------------ glTF / GLB

    /**
     * Başka programın (ya da uygulamanın) glTF/GLB dosyasını içe aktarır: üçgen sayısı [maxTriangles]'a düşürülür,
     * dokular 256 piksele küçültülüp saklanır. Model kaydedilmez (düzenleyici ya da çağıran kaydeder).
     */
    suspend fun importGlb(data: ByteArray, name: String, maxTriangles: Int): GltfImport = withContext(Dispatchers.Default) {
        val result = Gltf3.import(data, name, maxTriangles, ::decodeImage)
        result.textures.forEach { t -> textures.saveImported(t.id, t.name, t.texture) }
        result
    }

    private fun decodeImage(bytes: ByteArray, mime: String?): Texture? =
        BitmapCodec.pixels(bytes)?.let { (w, h, px) -> Texture(w, h, px) }

    // ------------------------------------------------------------------------------------------ resimler

    /** Küçük resim (saydam PNG). */
    suspend fun thumbnail(model: Model3D, size: Int = THUMB): ByteArray {
        val bmp = render(model, size, size, ground = false)
        try {
            return BitmapCodec.encode(bmp, opaque = false)
        } finally {
            bmp.recycle()
        }
    }

    /**
     * Modelin resmi: sahnedeki ışık, gölge ve kenar ayarlarıyla, saydam arka planlı, modele sığdırılmış ([margin]).
     * Dokular önceden belleğe alınır.
     */
    suspend fun render(model: Model3D, width: Int, height: Int, ground: Boolean = false, margin: Float = 0.06f): Bitmap {
        textures.preload(model.parts.flatMap { p -> listOfNotNull(p.material.texture) + p.faceMaterials.values.mapNotNull { it.texture } }.toSet())
        return withContext(Dispatchers.Default) {
            val view = View3.fit(model, model.camera, width, height, margin)
            val frame = Renderer.render(model, view, RenderOptions(textures = textures::cached, supersample = 2, ground = ground, background = 0))
            BitmapCodec.bitmap(frame.color, frame.width, frame.height)
        }
    }

    companion object {
        const val THUMB = 192
        private const val SAMPLES_KEY = "samples_version"
        /** v56 örnekleri 2; v59 tek örnek çizim 3 + örneğin sürümü. */
        const val SAMPLES_VERSION = 2 + Sketch3Example.VERSION
        private const val FORMAT_KEY = "format_version"
        private const val FORMAT_SKETCH = 3

        /** İçe aktarmada ayrıntı seçenekleri (üçgen sayısı): az, orta, çok. */
        val DETAIL_LEVELS = intArrayOf(2_000, 5_000, 12_000)
    }
}
