package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.abs

/**
 * v59 K13 (C5) modele boyama: boya katmanları ve kanalları, pürüzlülük/metalik/normal/ortam kapanması dokuları, dikişte
 * kesintisiz boyama ve taşırma, fotoğraf yansıtma, doku ayarları, dokulu OBJ ve USDZ dışa aktarma, USDZ (USDA) içe
 * aktarma, OBJ'nin kendi doku koordinatları.
 */
class V59K13Test {
    private val store = HashMap<String, Texture>()
    private val tex: (String) -> Texture? = { PaintLayers3.cached(it) ?: store[it] }

    private fun solid(w: Int, h: Int, c: Int) = Texture(w, h, IntArray(w * h) { c })

    private fun decode(bytes: ByteArray, @Suppress("UNUSED_PARAMETER") mime: String?): Texture? {
        val img = javax.imageio.ImageIO.read(bytes.inputStream()) ?: return null
        val px = IntArray(img.width * img.height)
        img.getRGB(0, 0, img.width, img.height, px, 0, img.width)
        return Texture(img.width, img.height, px)
    }

    /** Kameraya bakan levha (doku koordinatlı, 1×1). */
    private fun plate(id: String = "p", mat: Material = Material(color = 0xFF808080.toInt())): Part {
        val mesh = Mesh(floatArrayOf(-0.5f, -0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f), arrayOf(intArrayOf(0, 1, 2, 3)), arrayOf(floatArrayOf(0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f)))
        return Part(id, "Levha", mesh, null, material = mat, uv = UvMode.MESH)
    }

    private val view = View3(Camera3(0f, 0f, 0f, 1f, V3(0f, 0f, 0f)), 100, 100, 80f, 50f, 50f)

    private fun render(m: Model3D, light: Light = Light(0f, 30f, 1f, 0.3f)): IntArray =
        Renderer.render(m.copy(scene = SceneSettings(edges = false, ground = false, shadow = false, light = light)), view,
            RenderOptions(textures = tex, supersample = 1, ground = false, shadow = false, background = 0xFFFFFFFF.toInt())).color

    private fun lum(c: Int) = ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3

    @Test
    fun paintLayersFlattenIntoColorRoughAndMetal() {
        store["base"] = solid(8, 8, 0xFF0000FF.toInt())
        val red = Texture(8, 8, IntArray(64) { if (it < 32) 0xFFFF0000.toInt() else 0 })
        store["l1"] = red
        store["r1"] = Texture(8, 8, IntArray(64) { PaintLayers3.gray(0.1f) })
        val part = plate(mat = Material(color = -1, texture = "base", shine = 0.5f)).copy(
            paintLayers = listOf(PaintLayer3("L1", "Katman 1", opacity = 0.5f, color = "l1", rough = "r1"), PaintLayer3("L2", "Gizli", visible = false, color = "base")),
        )
        val flat = PaintLayers3.flatten(part, tex)
        assertTrue(flat.paintLayers.isEmpty())
        val c = tex(flat.material.texture!!)!!
        // Üst yarı: mavinin üstüne yarı örtücü kırmızı; alt yarı mavi
        assertEquals(0xFF800080.toInt(), c.px[0])
        assertEquals(0xFF0000FF.toInt(), c.px[40])
        val r = tex(flat.material.roughnessMap!!)!!
        assertEquals((0.1f * 0.5f + 0.5f * 0.5f), (r.px[0] shr 16 and 0xFF) / 255f, 0.01f)
        assertNull(flat.material.metallicMap)
        // Aynı girdi aynı birleştirilmiş doku; örtücülük değişince başka
        assertEquals(flat.material.texture, PaintLayers3.flatten(part, tex).material.texture)
        assertNotEquals(flat.material.texture, PaintLayers3.flatten(part.copy(paintLayers = part.paintLayers.map { it.copy(opacity = 1f) }), tex).material.texture)
        // Çizici boya katmanlı modeli çizer (kırmızılı mor)
        val px = render(Model3D("m", "M", listOf(part)))
        val top = px[30 * 100 + 50]
        assertTrue("üst yarıda kırmızı: ${Integer.toHexString(top)}", (top shr 16 and 0xFF) > 40)
        val bottom = px[70 * 100 + 50]
        assertTrue((bottom shr 16 and 0xFF) < 20)
    }

    @Test
    fun mapsChangeShading() {
        val plain = render(Model3D("m", "M", listOf(plate(mat = Material(color = 0xFF808080.toInt(), shine = 0.5f)))))
        // Düz normal dokusu (0,5; 0,5; 1) görüntüyü değiştirmez (yaklaşık)
        store["flat"] = solid(4, 4, 0xFF8080FF.toInt())
        store["tilt"] = solid(4, 4, 0xFFFF8080.toInt())
        store["dark"] = solid(4, 4, PaintLayers3.gray(0.1f))
        store["metal"] = solid(4, 4, PaintLayers3.gray(1f))
        val flatN = render(Model3D("m", "M", listOf(plate(mat = Material(color = 0xFF808080.toInt(), shine = 0.5f, normalMap = "flat")))))
        val c = 50 * 100 + 50
        assertTrue(abs(lum(plain[c]) - lum(flatN[c])) <= 12)
        val tilted = render(Model3D("m", "M", listOf(plate(mat = Material(color = 0xFF808080.toInt(), shine = 0.5f, normalMap = "tilt")))))
        assertTrue("eğik normal ışığı değiştirir", abs(lum(tilted[c]) - lum(flatN[c])) > 8)
        val ao = render(Model3D("m", "M", listOf(plate(mat = Material(color = 0xFF808080.toInt(), shine = 0.5f, aoMap = "dark")))))
        assertTrue("ortam kapanması koyulaştırır", lum(ao[c]) < lum(flatN[c]) - 10)
        val metal = render(Model3D("m", "M", listOf(plate(mat = Material(color = 0xFF808080.toInt(), shine = 0.5f, metallicMap = "metal")))))
        assertNotEquals(lum(metal[c]), lum(flatN[c]))
        assertTrue(Material(normalMap = "x").hasMaps); assertFalse(Material().hasMaps)
    }

    @Test
    fun codecKeepsMapsAndLayers() {
        val part = plate(mat = Material(roughnessMap = "r", metallicMap = "m", normalMap = "n", aoMap = "a"))
            .copy(paintLayers = listOf(PaintLayer3("L1", "Bir", true, 0.7f, "c1", null, "m1"), PaintLayer3("L2", "İki", false, 1f)))
        val m = Model3D("m", "M", listOf(part, plate("q")))
        val back = Model3DCodec.decode(Model3DCodec.encode(m))
        assertEquals(part.material, back.parts[0].material)
        assertEquals(part.paintLayers, back.parts[0].paintLayers)
        assertTrue(back.parts[1].paintLayers.isEmpty())
    }

    @Test
    fun seamlessStampingAndDilation() {
        // İki yüzlü dik açılı köşe; her yüz kendi doku adasında (sol yarı, sağ yarı)
        val mesh = Mesh(
            floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 1f, 1f, 0f, 0f, 1f, 0f, 0f, 0f, -1f, 0f, 1f, -1f),
            arrayOf(intArrayOf(0, 1, 2, 3), intArrayOf(4, 0, 3, 5)),
            arrayOf(floatArrayOf(0.5f, 1f, 1f, 1f, 1f, 0f, 0.5f, 0f), floatArrayOf(0f, 1f, 0.5f, 1f, 0.5f, 0f, 0f, 0f)),
        )
        val part = Part("k", "Köşe", mesh, null, uv = UvMode.MESH)
        val t = Texture(64, 32, IntArray(64 * 32))
        // Ortak kenarın (x = 0, z = 0) yakınında boya: iki yüze de geçer
        val n = PaintLayers3.stampWorld(part, t, V3(0.02f, 0.5f, 0.01f), 0.15f, 0xFFFF0000.toInt(), 1f, 0.8f, HashMap())
        assertEquals(2, n)
        val left = (0 until 32).count { x -> (0 until 32).any { y -> t.px[y * 64 + x] ushr 24 > 0 } }
        val right = (32 until 64).count { x -> (0 until 32).any { y -> t.px[y * 64 + x] ushr 24 > 0 } }
        assertTrue(left > 0 && right > 0)
        // Uzak nokta yalnız kendi yüzünü boyar
        val t2 = Texture(64, 32, IntArray(64 * 32))
        assertEquals(1, PaintLayers3.stampWorld(part, t2, V3(0.7f, 0.5f, 0f), 0.1f, 0xFFFF0000.toInt(), 1f, 0.8f, HashMap()))
        // Taşırma: kapsanmayan dokulara komşu renk
        val cov = BooleanArray(16) { it % 4 < 2 }
        val d = Texture(4, 4, IntArray(16) { if (it % 4 < 2) 0xFF00FF00.toInt() else 0 })
        PaintLayers3.dilate(d, cov, 1)
        assertEquals(0xFF00FF00.toInt(), d.px[2])
        assertEquals(0, d.px[3])
        PaintLayers3.dilate(d, cov, 2)
        assertEquals(0xFF00FF00.toInt(), d.px[3])
        // Yüz maskesi: sol ada
        val mask = PaintLayers3.faceMask(mesh, 1, 64, 32)
        assertTrue(mask[16 * 64 + 10]); assertFalse(mask[16 * 64 + 50])
        assertTrue(PaintLayers3.coverage(mesh, 64, 32).count { it } > 1900)
    }

    @Test
    fun photoProjection() {
        val part = plate()
        val m = Model3D("m", "M", listOf(part), scene = SceneSettings(edges = false, ground = false, shadow = false))
        val frame = Renderer.render(m, view, RenderOptions(supersample = 1, ground = false, shadow = false))
        val t = Texture(32, 32, IntArray(32 * 32))
        val photo = Texture(4, 4, IntArray(16) { i -> if (i % 4 < 2) 0xFFFF0000.toInt() else 0xFF0000FF.toInt() })
        // Fotoğraf ekranın ortasında, levhadan büyük
        val n = PaintLayers3.project(m, view, frame, 0, t, photo, PaintLayers3.Placement(0.5f, 0.5f, 1f))
        assertTrue("yansıtılan: $n", n > 800)
        // Levhanın solu kırmızı, sağı mavi (doku u ekran x'iyle aynı yönde)
        assertEquals(0xFFFF0000.toInt(), t.px[16 * 32 + 4] or 0xFF000000.toInt())
        assertEquals(0xFF0000FF.toInt(), t.px[16 * 32 + 28] or 0xFF000000.toInt())
        // Döndürülmüş yerleşimde renkler yer değiştirir
        val t2 = Texture(32, 32, IntArray(32 * 32))
        PaintLayers3.project(m, view, frame, 0, t2, photo, PaintLayers3.Placement(0.5f, 0.5f, 1f, rotation = 180f))
        assertEquals(0xFF0000FF.toInt(), t2.px[16 * 32 + 4] or 0xFF000000.toInt())
        // Arkada kalan (görünmeyen) parça boyanmaz
        val hidden = Model3D("m", "M", listOf(part.copy(position = V3(0f, 0f, -1f)), plate("front")))
        val f2 = Renderer.render(hidden, view, RenderOptions(supersample = 1, ground = false, shadow = false))
        assertEquals(0, PaintLayers3.project(hidden, view, f2, 0, Texture(32, 32, IntArray(1024)), photo, PaintLayers3.Placement(0.5f, 0.5f, 1f)))
    }

    @Test
    fun textureAdjustments() {
        val red = solid(2, 2, 0xFFFF0000.toInt())
        val hue = PaintLayers3.adjust(red, PaintLayers3.Adjust(hue = 180f))
        assertEquals(0xFF00FFFF.toInt(), hue.px[0])
        val desat = PaintLayers3.adjust(red, PaintLayers3.Adjust(saturation = -1f))
        assertEquals(desat.px[0] shr 16 and 0xFF, desat.px[0] and 0xFF)
        val lut = PaintLayers3.curveLut(PaintLayers3.Adjust(curveBlack = 0.5f))
        assertEquals(0f, lut[64], 1e-6f); assertEquals(1f, lut[255], 1e-6f)
        assertTrue(PaintLayers3.curveLut(PaintLayers3.Adjust(curveMid = 0.25f))[128] > 0.6f)
        val warm = PaintLayers3.adjust(solid(1, 1, 0xFF808080.toInt()), PaintLayers3.Adjust(midtones = floatArrayOf(1f, 0f, -1f)))
        assertTrue((warm.px[0] shr 16 and 0xFF) > (warm.px[0] and 0xFF))
        val alpha = PaintLayers3.adjust(solid(1, 1, 0x80FF0000.toInt()), PaintLayers3.Adjust(hue = 120f))
        assertEquals(0x80, alpha.px[0] ushr 24)
        assertTrue(PaintLayers3.Adjust().isIdentity)
        assertArrayEquals(red.px, PaintLayers3.adjust(red, PaintLayers3.Adjust()).px)
    }

    // ------------------------------------------------------------------------------------------ içe ve dışa aktarma

    private fun png(c: Int) = PngWriter.encode(solid(4, 4, c))

    @Test
    fun objWithNormalAoAndOwnUvs() {
        val obj = """
            mtllib a.mtl
            v 0 0 0
            v 1 0 0
            v 1 1 0
            v 0 1 0
            vt 0 0
            vt 1 0
            vt 1 1
            vt 0 1
            usemtl m
            f 1/1 2/2 3/3 4/4
        """.trimIndent()
        val mtl = "newmtl m\nKd 1 0 0\nnorm n.png\nmap_ao a.png\n"
        val glb = ObjImport.toGlb(obj, mapOf("a.mtl" to mtl.toByteArray(), "n.png" to png(0xFF8080FF.toInt()), "a.png" to png(0xFF404040.toInt())))
        val imp = Gltf3.import(glb, "kare", 1000, ::decode)
        val p = imp.model.parts.single()
        assertEquals(UvMode.MESH, p.uv)
        assertNotNull(p.mesh.uvs)
        assertNotNull(p.material.normalMap); assertNotNull(p.material.aoMap)
        assertTrue(imp.textures.any { it.id == p.material.aoMap && (it.texture.px[0] shr 16 and 0xFF) in 60..70 })
        // Dokusuz OBJ'de de kendi doku koordinatları korunur
        val bare = Gltf3.import(ObjImport.toGlb(obj), "kare", 1000, ::decode).model.parts.single()
        assertEquals(UvMode.MESH, bare.uv)
        assertTrue(UvPaint.hasUv(bare))
    }

    private fun texturedModel(): Model3D {
        store["c"] = solid(4, 4, 0xFFFF0000.toInt())
        store["n"] = solid(4, 4, 0xFF8080FF.toInt())
        store["r"] = solid(4, 4, PaintLayers3.gray(0.3f))
        val part = plate(mat = Material(color = -1, texture = "c", normalMap = "n", roughnessMap = "r"))
        return Model3D("m", "Kare", listOf(part, Part("k", "Küp", Primitives.cube(), null, position = V3(2f, 0f, 0f))))
    }

    @Test
    fun texturedObjExportRoundTrips() {
        val files = ModelExport3.obj(texturedModel(), tex)
        val mtl = files.getValue("model.mtl").toString(Charsets.UTF_8)
        assertTrue(mtl.contains("map_Kd textures/color_"))
        assertTrue(mtl.contains("norm textures/normal_"))
        assertTrue(mtl.contains("map_Pr textures/roughness_"))
        assertTrue(files.keys.count { it.endsWith(".png") } >= 3)
        val obj = files.getValue("model.obj").toString(Charsets.UTF_8)
        assertTrue(obj.lines().count { it.startsWith("o ") } == 2)
        val back = Gltf3.import(ObjImport.toGlb(obj, files - "model.obj"), "geri", 5000, ::decode)
        assertEquals(2, back.model.parts.size)
        assertTrue(back.model.parts.any { it.material.texture != null && it.material.normalMap != null })
    }

    @Test
    fun usdzExportAndImport() {
        val z = ModelExport3.usdz(texturedModel(), tex)
        // Yerel başlıklar: her verinin başı 64'e hizalı, ilk dosya USDA
        var o = 0; var first: String? = null; var count = 0
        val bb = java.nio.ByteBuffer.wrap(z).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        while (o + 30 <= z.size && bb.getInt(o) == 0x04034b50) {
            val nl = bb.getShort(o + 26).toInt(); val el = bb.getShort(o + 28).toInt(); val size = bb.getInt(o + 18)
            val name = String(z, o + 30, nl)
            if (first == null) first = name
            val data = o + 30 + nl + el
            assertEquals("$name hizası", 0, data % 64)
            o = data + size; count++
        }
        assertEquals("model.usda", first)
        assertTrue(count >= 3)
        val usda = UsdzImport3.unzip(z).getValue("model.usda").toString(Charsets.UTF_8)
        assertTrue(usda.contains("UsdPreviewSurface") && usda.contains("inputs:normal.connect") && usda.contains("primvars:st"))
        // Android içe aktarma (USDA): iki parça, renk dokusu
        val imp = Gltf3.import(UsdzImport3.toGlb(z), "usdz", 5000, ::decode)
        assertEquals(2, imp.model.parts.size)
        assertTrue(imp.model.parts.any { it.material.texture != null })
        // İkili USD anlaşılır hatayla reddedilir
        val bin = ModelExport3.usdzPack(linkedMapOf("model.usdc" to "PXR-USDC....".toByteArray()))
        try { UsdzImport3.toGlb(bin); fail() } catch (e: UsdzImport3.UsdzException) { assertEquals(UsdzImport3.BINARY, e.message) }
    }

    @Test
    fun glbCarriesMaps() {
        store["m"] = solid(4, 4, PaintLayers3.gray(1f))
        val part = plate(mat = Material(color = -1, texture = "c", normalMap = "n", roughnessMap = "r", metallicMap = "m", aoMap = "n"))
        store["c"] = solid(4, 4, 0xFFFF0000.toInt()); store["n"] = solid(4, 4, 0xFF8080FF.toInt()); store["r"] = solid(4, 4, PaintLayers3.gray(0.3f))
        val glb = Gltf3.write(Model3D("m", "M", listOf(part)), GltfWriteOptions(embedTextures = true, textures = tex))
        val json = String(glb, 20, java.nio.ByteBuffer.wrap(glb).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt(12))
        assertTrue(json.contains("metallicRoughnessTexture") && json.contains("normalTexture") && json.contains("occlusionTexture"))
        // Uygulamanın kendi GLB'si kayıpsız okunur (dokular dg ekleriyle); dış okuyucu yolunu zorlamak için ekleri olmayan GLB
        val plainOwn = Gltf3.import(glb, "geri", 5000, ::decode)
        assertNotNull(plainOwn.model.parts.single().material.normalMap)
        // Boya katmanlı model GLB'ye düzleştirilerek yazılır
        store["l"] = solid(4, 4, 0xFF00FF00.toInt())
        val layered = Model3D("m", "M", listOf(plate().copy(paintLayers = listOf(PaintLayer3("L", "L", color = "l")))))
        val g2 = Gltf3.write(layered, GltfWriteOptions(embedTextures = true, textures = tex))
        assertTrue(String(g2, 20, java.nio.ByteBuffer.wrap(g2).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt(12)).contains("baseColorTexture"))
    }
}
