package com.karapp.drawguidance

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.karapp.drawguidance.platform.Stylus
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DScreen
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3DViewModel
import com.karapp.drawguidance.ui.screens.sketch3d.Sketch3Pen
import com.karapp.drawguidance.ui.screens.sketch3d.SketchTool
import com.karapp.drawguidance.ui.theme.DrawGuidanceTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** v58 B5 3B Çizim'de kalem: ayarlara uyma, silgi ucu, avuç reddi, ara noktalar (eğim ve yön dahil). */
class V58Sketch3PenRulesTest {
    private val on = Sketch3Pen.Settings()

    @Test
    fun toolPressureAndPalmRules() {
        assertEquals(SketchTool.ERASER, Sketch3Pen.toolFor(SketchTool.PEN, eraserTip = true, sideButton = false, settings = on))
        assertEquals(SketchTool.ERASER, Sketch3Pen.toolFor(SketchTool.PEN, eraserTip = false, sideButton = true, settings = on))
        assertEquals("yan tuş silgi ayarı kapalı", SketchTool.PEN,
            Sketch3Pen.toolFor(SketchTool.PEN, false, true, on.copy(sideButtonErases = false)))
        assertEquals("dolgu aracı değişmez", SketchTool.FILL, Sketch3Pen.toolFor(SketchTool.FILL, true, true, on))
        assertEquals(0.4f, Sketch3Pen.pressure(0.4f, stylus = true, settings = on))
        assertEquals("parmakta basınç 1", 1f, Sketch3Pen.pressure(0.4f, stylus = false, settings = on))
        assertEquals("basınç ayarı kapalı", 1f, Sketch3Pen.pressure(0.4f, true, on.copy(pressure = false)))
        assertEquals("kalem tanıma kapalı", 1f, Sketch3Pen.pressure(0.4f, true, on.copy(penFeatures = false)))
        assertEquals(0f, Sketch3Pen.tilt(0.5f, true, on.copy(tilt = false)))
        assertEquals(0.5f, Sketch3Pen.tilt(0.5f, true, on))
        assertTrue(Sketch3Pen.palmRejects(penDrawing = true, pressedCount = 2))
        assertFalse(Sketch3Pen.palmRejects(penDrawing = false, pressedCount = 2))
        assertNull(Sketch3Pen.pressures(listOf(Sketch3Pen.Sample(0f, 0f, 0), Sketch3Pen.Sample(1f, 0f, 1))))
        assertEquals(2, Sketch3Pen.pressures(listOf(Sketch3Pen.Sample(0f, 0f, 0, 0.5f), Sketch3Pen.Sample(1f, 0f, 1)))!!.size)
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = TestDrawGuidanceApp::class, qualifiers = "tr-w1280dp-h800dp-xhdpi")
class V58Sketch3PenUiTest : V23EditorBase() {
    @After fun restore() { Stylus.set(Stylus.pressure, true) }

    private lateinit var vm: Sketch3DViewModel
    private var origin = Offset.Zero
    private var w = 0f
    private var h = 0f

    private fun open() {
        waitForText("Henüz bir tuvaliniz yok", substring = true)
        val k = GlobalContext.get()
        vm = Sketch3DViewModel(k.get(), k.get(), null, k.get(), images = k.get())
        compose.runOnUiThread { compose.activity.setContent { DrawGuidanceTheme(darkTheme = false) { Sketch3DScreen(null, onBack = {}, showIntro = false, vm = vm) } } }
        waitFor { exists("sketch3d_screen") && vm.currentView() != null }
        settleFor(600)
        val node = compose.onNodeWithTag("sketch3d_viewport").fetchSemanticsNode()
        origin = node.positionInWindow
        w = node.size.width.toFloat(); h = node.size.height.toFloat()
    }

    private data class Ptr(val id: Int, val tool: Int, val at: Offset, val tilt: Float = 0f)

    private fun coords(p: Ptr, pressure: Float) = MotionEvent.PointerCoords().apply {
        x = origin.x + p.at.x; y = origin.y + p.at.y; this.pressure = pressure; size = 0.05f
        setAxisValue(MotionEvent.AXIS_TILT, p.tilt)
    }

    private fun ev(action: Int, down: Long, time: Long, ptrs: List<Ptr>, pressure: Float = 0.6f): MotionEvent {
        val props = ptrs.map { p -> MotionEvent.PointerProperties().apply { id = p.id; toolType = p.tool } }.toTypedArray()
        val cs = ptrs.map { coords(it, pressure) }.toTypedArray()
        return MotionEvent.obtain(down, time, action, ptrs.size, props, cs, 0, 0, 1f, 1f, 0, 0,
            InputDevice.SOURCE_STYLUS or InputDevice.SOURCE_TOUCHSCREEN, 0)
    }

    private fun send(e: MotionEvent) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchTouchEvent(e) }
        e.recycle()
        compose.waitForIdle()
    }

    private fun at(fx: Float, fy: Float) = Offset(w * fx, h * fy)

    @Test
    fun palmDuringPenStrokeIsIgnored() {
        open()
        val yaw = vm.camera().yaw
        val t0 = SystemClock.uptimeMillis()
        val pen = MotionEvent.TOOL_TYPE_STYLUS
        val finger = MotionEvent.TOOL_TYPE_FINGER
        fun penAt(i: Int) = Ptr(0, pen, at(0.3f + i * 0.02f, 0.5f))
        send(ev(MotionEvent.ACTION_DOWN, t0, t0, listOf(penAt(0)), 0.5f))
        for (i in 1..5) send(ev(MotionEvent.ACTION_MOVE, t0, t0 + i * 8L, listOf(penAt(i)), 0.5f))
        // Avuç değer, kalemle birlikte hareket eder ve kalkar
        val palm = { j: Int -> Ptr(1, finger, at(0.75f - j * 0.03f, 0.8f)) }
        send(ev(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), t0, t0 + 48L, listOf(penAt(5), palm(0))))
        for (i in 6..12) send(ev(MotionEvent.ACTION_MOVE, t0, t0 + i * 8L, listOf(penAt(i), palm(i - 5)), 0.7f))
        send(ev(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), t0, t0 + 104L, listOf(penAt(12), palm(7))))
        for (i in 13..15) send(ev(MotionEvent.ACTION_MOVE, t0, t0 + i * 8L, listOf(penAt(i)), 0.7f))
        send(ev(MotionEvent.ACTION_UP, t0, t0 + 130L, listOf(penAt(15)), 0.7f))
        waitFor { vm.model.value!!.strokes.size == 1 }
        val st = vm.model.value!!.strokes[0]
        assertNotNull("kalem basıncı kaydedildi", st.widths)
        assertEquals("avuç sahneyi döndürmedi", yaw, vm.camera().yaw, 1e-4f)
    }

    @Test
    fun eraserTipErasesAndHistoryKeepsTilt() {
        open()
        val t0 = SystemClock.uptimeMillis()
        val pen = MotionEvent.TOOL_TYPE_STYLUS
        // Ara noktalı çizgi: her olayda 3 geçmiş nokta (eğim 0.6 rad)
        send(ev(MotionEvent.ACTION_DOWN, t0, t0, listOf(Ptr(0, pen, at(0.2f, 0.5f), 0.6f))))
        for (i in 1..5) {
            val e = ev(MotionEvent.ACTION_MOVE, t0, t0 + i * 16L - 12L, listOf(Ptr(0, pen, at(0.2f + (i - 0.75f) * 0.1f, 0.5f), 0.6f)))
            for (hh in 1..2) e.addBatch(t0 + i * 16L - 12L + hh * 4L, arrayOf(coords(Ptr(0, pen, at(0.2f + (i - 0.75f + hh * 0.25f) * 0.1f, 0.5f), 0.6f), 0.6f)), 0)
            e.addBatch(t0 + i * 16L, arrayOf(coords(Ptr(0, pen, at(0.2f + i * 0.1f, 0.5f), 0.6f), 0.6f)), 0)
            send(e)
        }
        send(ev(MotionEvent.ACTION_UP, t0, t0 + 90L, listOf(Ptr(0, pen, at(0.7f, 0.5f), 0.6f))))
        waitFor { vm.model.value!!.strokes.size == 1 }
        val tilts = vm.lastPen.first
        assertNotNull("eğim okundu", tilts)
        assertEquals("ilk nokta + her olayda 4 nokta", 1 + 5 * 4, tilts!!.size)
        assertEquals(0.6f / (Math.PI / 2).toFloat(), tilts[3], 1e-3f)
        // Silgi ucu (araç kalemde kalır) çizgiyi ikiye böler
        val t1 = SystemClock.uptimeMillis()
        val eraser = MotionEvent.TOOL_TYPE_ERASER
        send(ev(MotionEvent.ACTION_DOWN, t1, t1, listOf(Ptr(0, eraser, at(0.45f, 0.3f)))))
        for (i in 1..12) send(ev(MotionEvent.ACTION_MOVE, t1, t1 + i * 8L, listOf(Ptr(0, eraser, at(0.45f, 0.3f + i * 0.035f)))))
        send(ev(MotionEvent.ACTION_UP, t1, t1 + 110L, listOf(Ptr(0, eraser, at(0.45f, 0.72f)))))
        waitFor { vm.model.value!!.strokes.size == 2 }
        assertEquals(SketchTool.PEN, vm.tool.value)
    }

    @Test
    fun pressureSettingOffDrawsFlatWidth() {
        open()
        Stylus.set(Stylus.pressure, false)
        val t0 = SystemClock.uptimeMillis()
        val pen = MotionEvent.TOOL_TYPE_STYLUS
        send(ev(MotionEvent.ACTION_DOWN, t0, t0, listOf(Ptr(0, pen, at(0.3f, 0.4f))), 0.3f))
        for (i in 1..8) send(ev(MotionEvent.ACTION_MOVE, t0, t0 + i * 8L, listOf(Ptr(0, pen, at(0.3f + i * 0.03f, 0.4f))), 0.2f + i * 0.08f))
        send(ev(MotionEvent.ACTION_UP, t0, t0 + 80L, listOf(Ptr(0, pen, at(0.54f, 0.4f))), 0.9f))
        waitFor { vm.model.value!!.strokes.size == 1 }
        // Basınç ayarı kapalıyken kalınlık basınçla değişmez: yalnız uçlarda ön ayarın incelmesi, ortada tam kalınlık
        // (basınç 0,2–0,84 kullanılsaydı en kalın yer 0,89 olurdu)
        val ws = vm.model.value!!.strokes[0].widths
        if (ws != null) assertEquals("en kalın yer tam kalınlık", 1f, ws.max(), 1e-3f)
    }
}
