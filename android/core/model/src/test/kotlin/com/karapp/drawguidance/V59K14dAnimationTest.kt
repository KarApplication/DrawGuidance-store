package com.karapp.drawguidance

import com.karapp.drawguidance.data.model.AnimationAssist
import com.karapp.drawguidance.data.model.AnimationAssist.Loop
import com.karapp.drawguidance.data.model.Layer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v59 K14d animasyon yardımcısının saf kuralları (iOS `V59K14dTests` aynı değerleri bekler). */
class V59K14dAnimationTest {
    private fun layers(n: Int) = List(n) { Layer("L$it", "Kare ${it + 1}", opacity = 1f) }

    @Test
    fun framesSkipBackgroundAndForeground() {
        val s = AnimationAssist.Settings()
        assertEquals(listOf(0, 1, 2, 3), AnimationAssist.frameIndices(4, s))
        assertEquals(listOf(1, 2, 3), AnimationAssist.frameIndices(4, s.copy(background = true)))
        assertEquals(listOf(1, 2), AnimationAssist.frameIndices(4, s.copy(background = true, foreground = true)))
        // Tek katmanda arka plan kare yutmaz; iki katmanda ön plan, arka planla birlikte tek kareyi bırakmaz
        assertEquals(listOf(0), AnimationAssist.frameIndices(1, s.copy(background = true)))
        assertEquals(listOf(1), AnimationAssist.frameIndices(2, s.copy(background = true, foreground = true)))
        assertEquals(emptyList<Int>(), AnimationAssist.frameIndices(0, s))
    }

    @Test
    fun onionSkinFadesWithDistanceAndHidesFarFrames() {
        val ls = layers(6)
        val s = AnimationAssist.Settings(onionFrames = 2, onionOpacity = 0.4f)
        val d = AnimationAssist.displayLayers(ls, 3, s)
        assertEquals(1f, d[3].opacity, 1e-6f)
        assertTrue(d[3].visible)
        assertEquals(0.4f, d[2].opacity, 1e-6f)
        assertEquals(0.4f, d[4].opacity, 1e-6f)
        assertEquals(0.2f, d[1].opacity, 1e-6f)
        assertEquals(0.2f, d[5].opacity, 1e-6f)
        assertFalse(d[0].visible)
        // Soğan kabuğu kapalı: yalnız etkin kare
        val off = AnimationAssist.displayLayers(ls, 3, s, onion = false)
        assertEquals(listOf(false, false, false, true, false, false), off.map { it.visible })
        // Arka plan katmanı her zaman görünür, kare sayılmaz
        val bg = AnimationAssist.displayLayers(ls, 0, s.copy(background = true), onion = false)
        assertTrue(bg[0].visible && bg[1].visible && !bg[2].visible)
        // Kullanıcının gizlediği katman gizli kalır, opaklık katmanınkiyle çarpılır
        val custom = ls.toMutableList().apply { this[2] = this[2].copy(opacity = 0.5f) }
        assertEquals(0.2f, AnimationAssist.displayLayers(custom, 3, s)[2].opacity, 1e-6f)
    }

    @Test
    fun playbackSequences() {
        assertEquals(listOf(0, 1, 2, 3), AnimationAssist.sequence(4, Loop.LOOP))
        assertEquals(listOf(0, 1, 2, 3, 2, 1), AnimationAssist.sequence(4, Loop.PING_PONG))
        assertEquals(listOf(0, 1), AnimationAssist.sequence(2, Loop.PING_PONG))
        assertEquals(listOf(0, 1, 2, 3, 0, 1), (0 until 6).map { AnimationAssist.playFrame(it, 4, Loop.LOOP) })
        assertEquals(listOf(0, 1, 2, 1, 0, 1), (0 until 6).map { AnimationAssist.playFrame(it, 3, Loop.PING_PONG) })
        assertEquals(listOf(0, 1, 2, 2, 2), (0 until 5).map { AnimationAssist.playFrame(it, 3, Loop.ONE_SHOT) })
        assertTrue(AnimationAssist.finished(2, 3, Loop.ONE_SHOT))
        assertFalse(AnimationAssist.finished(2, 3, Loop.LOOP))
    }

    @Test
    fun activeFrameAndTimingAndNames() {
        val ls = layers(5)
        val s = AnimationAssist.Settings(background = true)
        assertEquals(2, AnimationAssist.frameOf(ls, "L3", s))
        // Arka plan katmanı etkinse en yakın kare
        assertEquals(0, AnimationAssist.frameOf(ls, "L0", s))
        assertEquals(0, AnimationAssist.frameOf(ls, "yok", s))
        assertEquals(3, AnimationAssist.videoRepeat(8))
        assertEquals(24, AnimationAssist.videoFps(8))
        assertEquals(1, AnimationAssist.videoRepeat(30))
        assertEquals(30, AnimationAssist.videoFps(30))
        assertEquals(13, AnimationAssist.gifDelayCs(8))
        assertEquals(3, AnimationAssist.gifDelayCs(30))
        assertEquals(100, AnimationAssist.gifDelayCs(1))
        assertEquals("Kare 6", AnimationAssist.nextFrameName("Kare", ls))
        val clash = ls + Layer("x", "Kare 7")
        assertEquals("Kare 8", AnimationAssist.nextFrameName("Kare", clash))
        // Ayarlar sınırlara çekilir
        val n = AnimationAssist.Settings(fps = 99, onionFrames = 9, onionOpacity = 0f).normalized()
        assertEquals(30, n.fps); assertEquals(5, n.onionFrames); assertEquals(0.05f, n.onionOpacity, 1e-6f)
    }
}
