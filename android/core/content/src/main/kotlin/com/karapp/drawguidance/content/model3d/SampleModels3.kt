package com.karapp.drawguidance.content.model3d

/**
 * v59 madde 6: 3B Çizim'deki "Örnek modeller" uygulamaya gömülüdür: [Catalog3D] modelleri program içinde kurulur
 * (indirme, dosya ya da sunucu paketi yok). Swift `SampleModels3` aynı.
 */
object SampleModels3 {

    /** Kategoriler ve modeller (sıra seçicide de bu). */
    fun categories(): List<Pair<String, List<CatalogItem>>> = Catalog3D.categories.map { c -> c to Catalog3D.all.filter { it.category == c } }

    /**
     * Modelin parçalarını sahneye yerleştirir: bütün parçaların ortak kutusunun yatay merkezi [at]'e (x, z), en alt
     * noktası zemine (y = 0) gelir. Parçalar yeni kimlik alır ve [layer] katmanına geçer; kaynak modelin grupları
     * taşınmaz (grup kimliği boşaltılır). Görünmeyen parçalar atlanır.
     */
    fun place(parts: List<Part>, at: V3, newId: () -> String, layer: String?): List<Part> {
        val shown = parts.filter { it.visible && it.mesh.vertexCount > 0 }
        if (shown.isEmpty()) return emptyList()
        var box: Box3? = null
        for (p in shown) { val b = ModelEdit.worldBounds(p); box = box?.union(b) ?: b }
        val b = box ?: return emptyList()
        val shift = V3(at.x - b.center.x, -b.min.y, at.z - b.center.z)
        return shown.map { p -> p.copy(id = newId(), position = p.position + shift, layer = layer, group = null, locked = false) }
    }
}
