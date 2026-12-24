package com.karapp.drawguidance.platform

import android.app.Activity
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import com.karapp.drawguidance.diagnostics.AppLog
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * v64 K14 açılış ölçümü ve ilk kare işareti. Süreler süreç başlangıcından itibarendir; ilk kare çizilince tek satır günlüğe
 * yazılır ("açılış: uygulama 180 ms, etkinlik 260 ms, ilk kare 540 ms"). İkincil işler [awaitFirstFrame] ile ilk kareyi bekler.
 * iOS eşi `Core/Support/Startup.swift`.
 */
object Startup {
    private val marks = LinkedHashMap<String, Long>()
    private var latch = CountDownLatch(1)
    @Volatile private var start = 0L

    /** Uygulama sınıfı açıldı (sürecin başlangıcı Android 7'den itibaren sistemden okunur). */
    @Synchronized
    fun begin(processStart: Long = processStart(), now: Long = SystemClock.elapsedRealtime()) {
        marks.clear(); latch = CountDownLatch(1)
        start = processStart.takeIf { it in 1..now } ?: now
    }

    @Synchronized
    fun mark(name: String, now: Long = SystemClock.elapsedRealtime()) {
        if (start > 0L && name !in marks) marks[name] = now - start
    }

    @Synchronized
    fun summary(): String = marks.entries.joinToString { "${it.key} ${it.value} ms" }

    /** İlk kare çizildi: bekleyen ikincil işler başlar. */
    fun firstFrame() {
        val gate = synchronized(this) { latch }
        if (gate.count == 0L) return
        mark("ilk kare"); gate.countDown()
        AppLog.i("DrawGuidance", "açılış: " + summary())
    }

    /** İlk kareyi bekler; ekran açılmadan başlayan süreçte (arka plan işi) en çok [timeoutMs]. */
    fun awaitFirstFrame(timeoutMs: Long): Boolean {
        val gate = synchronized(this) { latch }
        return runCatching { gate.await(timeoutMs, TimeUnit.MILLISECONDS) }.getOrDefault(false)
    }

    /** [activity] penceresinin ilk çizimini izler; sisteme "tam çizildi" bildirir (Play Console ve Perfetto ölçümü). */
    fun watch(activity: Activity) {
        if (synchronized(this) { latch.count == 0L }) return
        val view = activity.window.decorView
        // Android 8 öncesinde ekrana bağlanmamış görünümün çizim dinleyicisi kaybolur: bağlanınca eklenir
        if (view.isAttachedToWindow) onNextDraw(activity, view)
        else view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { v.removeOnAttachStateChangeListener(this); onNextDraw(activity, v) }
            override fun onViewDetachedFromWindow(v: View) = Unit
        })
    }

    private fun onNextDraw(activity: Activity, view: View) {
        view.viewTreeObserver.addOnDrawListener(object : ViewTreeObserver.OnDrawListener {
            private var seen = false
            override fun onDraw() {
                if (seen) return
                seen = true
                // Dinleyici çizim sırasında kaldırılamaz; kare bitince işaretlenir
                view.post {
                    runCatching { view.viewTreeObserver.removeOnDrawListener(this) }
                    firstFrame()
                    runCatching { activity.reportFullyDrawn() }
                }
            }
        })
    }

    private fun processStart(): Long = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) Process.getStartElapsedRealtime() else 0L
}
