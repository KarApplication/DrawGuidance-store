package com.karapp.drawguidance.content.model3d

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** v58 B7 OBJ içe aktarma, otomatik doku yerleşimi, ışından doku koordinatı, damga, dokulu GLB gidiş-dönüş. */
class V58UvPaintTest {
    private val cubeObj = """
        # birim küp, doku koordinatlı
        mtllib kup.mtl
        o Kup
        v -0.5 0 -0.5
        v 0.5 0 -0.5
        v 0.5 1 -0.5
        v -0.5 1 -0.5
        v -0.5 0 0.5
        v 0.5 0 0.5
        v 0.5 1 0.5
        v -0.5 1 0.5
        vt 0 0
        vt 1 0
        vt 1 1
        vt 0 1
        usemtl Kirmizi
        f 5/1 6/2 7/3 8/4
        f 2/1 1/2 4/3 3/4
        f 1/1 5/2 8/3 4/4
        f 6/1 2/2 3/3 7/4
        f 8/1 7/2 3/3 4/4
        f 1/1 2/2 6/3 5/4
    """.trimIndent()

    private fun png(w: Int, h: Int, color: Int): ByteArray {
        val img = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until h) for (x in 0 until w) img.setRGB(x, y, color)
        return java.io.ByteArrayOutputStream().also { javax.imageio.ImageIO.write(img, "png", it) }.toByteArray()
    }

    private fun decode(bytes: ByteArray, mime: String?): Texture? {
        val img = javax.imageio.ImageIO.read(bytes.inputStream()) ?: return null
        val px = IntArray(img.width * img.height); img.getRGB(0, 0, img.width, img.height, px, 0, img.width)
        return Texture(img.width, img.height, px)
    }

    @Test
    fun objWithMtlAndTextureImports() {
        val mtl = "newmtl Kirmizi\nKd 0.9 0.1 0.1\nmap_Kd dokular/kare.png\n".toByteArray()
        val glb = ObjImport.toGlb(cubeObj, mapOf("kup.mtl" to mtl, "kare.png" to png(8, 8, 0xFF2196F3.toInt())))
        assertTrue(Gltf3.isGlb(glb))
        val imp = Gltf3.import(glb, "Küp", 5000, ::decode)
        val part = imp.model.parts.single()
        assertEquals(UvMode.MESH, part.uv)
        assertNotNull(part.mesh.uvs)
        assertEquals(1, imp.textures.size)
        assertEquals(part.material.texture, imp.textures.single().id)
        // Ölçek: en uzun kenar 1,6; zemine oturur
        val box = ModelEdit.worldBounds(part)
        assertEquals(1.6f, box.max.y - box.min.y, 0.02f)
        assertEquals(0f, box.min.y, 0.01f)
        // Dokusuz MTL rengi korunur (sRGB → doğrusal → sRGB)
        val plain = Gltf3.import(ObjImport.toGlb(cubeObj, mapOf("kup.mtl" to "newmtl Kirmizi\nKd 0.9 0.1 0.1\n".toByteArray())), "K", 5000, ::decode)
        val c = plain.model.parts.single().material.color
        assertEquals(230f, (c shr 16 and 0xFF).toFloat(), 3f)
        assertEquals(26f, (c shr 8 and 0xFF).toFloat(), 3f)
        // Doku koordinatsız OBJ: kutu eşlemesi
        val noUv = cubeObj.lines().filterNot { it.trim().startsWith("vt") }.joinToString("\n").replace(Regex("/\\d"), "")
        assertEquals(UvMode.BOX, Gltf3.import(ObjImport.toGlb(noUv), "K", 5000, ::decode).model.parts.single().uv)
    }

    @Test
    fun objErrorsAreReadable() {
        for ((text, msg) in listOf("v 0 0 0\nf 1 2 3\n" to ObjImport.BAD, "# boş\n" to ObjImport.NO_FACES, "v a b c\n" to ObjImport.BAD)) {
            try { ObjImport.toGlb(text); fail(text) } catch (e: ObjImport.ObjException) { assertTrue(e.message!!, e.message!!.contains(msg, ignoreCase = true)) }
        }
        // Eksi sıralar ve üçgenden büyük yüzler
        val glb = ObjImport.toGlb("v 0 0 0\nv 1 0 0\nv 1 1 0\nv 0 1 0\nf -4 -3 -2 -1\n")
        assertEquals(2, Gltf3.import(glb, "q", 100, ::decode).model.parts.single().mesh.faceCount)
    }

    @Test
    fun atlasCellsAreInsideUnitSquareAndSeparate() {
        val part = ModelEdit.newPart(PrimitiveKind.CUBE, "c", 0)
        val prepared = UvPaint.prepare(part)
        assertTrue(UvPaint.hasUv(prepared))
        val uvs = prepared.mesh.uvs!!
        val boxes = uvs.map { u -> floatArrayOf((0 until u.size / 2).minOf { u[2 * it] }, (0 until u.size / 2).minOf { u[2 * it + 1] }, (0 until u.size / 2).maxOf { u[2 * it] }, (0 until u.size / 2).maxOf { u[2 * it + 1] }) }
        boxes.forEach { b -> assertTrue(b[0] >= 0f && b[1] >= 0f && b[2] <= 1f && b[3] <= 1f) }
        for (i in boxes.indices) for (j in i + 1 until boxes.size) {
            val a = boxes[i]; val b = boxes[j]
            assertTrue("hücreler çakışıyor $i $j", a[2] <= b[0] + 1e-5f || b[2] <= a[0] + 1e-5f || a[3] <= b[1] + 1e-5f || b[3] <= a[1] + 1e-5f)
        }
        // Zaten doku koordinatlı parça değişmez
        assertTrue(UvPaint.prepare(prepared).mesh === prepared.mesh)
    }

    @Test
    fun rayToUvAndStamp() {
        // Kameraya bakan kare (z = 0), köşe doku koordinatları bilinen
        val mesh = Mesh(floatArrayOf(-1f, 0f, 0f, 1f, 0f, 0f, 1f, 2f, 0f, -1f, 2f, 0f), arrayOf(intArrayOf(0, 1, 2, 3)), arrayOf(floatArrayOf(0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f)))
        val part = Part("q", "q", mesh, null, uv = UvMode.MESH)
        val model = Model3D("m", "m", listOf(part), camera = Camera3(yaw = 0f, pitch = 0f, persp = 0f, target = V3(0f, 1f, 0f)))
        val view = View3.editor(model.camera, 400, 400)
        val c = view.project(V3(0f, 1f, 0f))
        val hit = Pick3.pick(model, view, c[0], c[1])!!
        val uv = UvPaint.uvAt(part, hit.face, hit.point)!!
        assertEquals(0.5f, uv[0], 1e-3f); assertEquals(0.5f, uv[1], 1e-3f)
        val q = view.project(V3(0.5f, 1.5f, 0f))
        val h2 = Pick3.pick(model, view, q[0], q[1])!!
        val uv2 = UvPaint.uvAt(part, h2.face, h2.point)!!
        assertEquals(0.75f, uv2[0], 1e-3f); assertEquals(0.25f, uv2[1], 1e-3f)
        // Damga: merkez boyanır, uzak piksel değişmez; kenarda sarar
        val t = UvPaint.baseTexture(part, null, 64)
        UvPaint.stamp(t, 0.5f, 0.5f, 4f, 0xFFFF0000.toInt(), 1f)
        assertEquals(0xFFFF0000.toInt(), t.px[32 * 64 + 32])
        assertEquals(part.material.color or (0xFF shl 24), t.px[0])
        UvPaint.stamp(t, 0.0f, 0.5f, 3f, 0xFF00FF00.toInt(), 1f)
        assertEquals(0xFF00FF00.toInt(), t.px[32 * 64 + 63])
        // Ekran izi: soldan sağa yürüyen dokunuşlar artan u
        val a = view.project(V3(-0.8f, 1f, 0f)); val b = view.project(V3(0.8f, 1f, 0f))
        val dabs = UvPaint.dabs(model, view, floatArrayOf(a[0], a[1], b[0], b[1]), 10f, { 256 to 256 })
        assertTrue(dabs.size > 5)
        assertTrue(dabs.zipWithNext().all { (p, n) -> n.u > p.u })
        assertTrue(dabs.all { it.radius > 0f })
        // Yalnız verilen parça
        assertTrue(UvPaint.dabs(model, view, floatArrayOf(a[0], a[1], b[0], b[1]), 10f, { 256 to 256 }, only = 5).isEmpty())
    }

    @Test
    fun paintedTextureSurvivesGlbExportAndImport() {
        val part = UvPaint.prepare(ModelEdit.newPart(PrimitiveKind.CUBE, "c", 0))
        val tex = UvPaint.baseTexture(part, null, 64)
        val uv0 = part.mesh.uvs!![0]
        val cu = (uv0[0] + uv0[2] + uv0[4] + uv0[6]) / 4f; val cv = (uv0[1] + uv0[3] + uv0[5] + uv0[7]) / 4f
        UvPaint.stamp(tex, cu, cv, 3f, 0xFF00C853.toInt(), 1f)
        val id = UvPaint.PREFIX + "c.1"
        val painted = part.copy(material = part.material.copy(texture = id))
        val model = Model3D("m", "m", listOf(painted))
        val glb = Gltf3.write(model, GltfWriteOptions(embedTextures = true, textures = { if (it == id) tex else null }))
        // Uygulamanın kendi GLB'si kayıpsız okunur; doku kimliği aynı
        assertEquals(id, Gltf3.read(glb)!!.parts.single().material.texture)
        assertTrue(glb.size > 200)
    }
}
