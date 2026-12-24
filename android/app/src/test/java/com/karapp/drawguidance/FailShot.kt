package com.karapp.drawguidance

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.WindowManager
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.io.File

/** Test kalınca o anki bütün pencereler `DG_FAIL_SHOTS` klasörüne resim olarak yazılır (değişken yoksa etkisiz). */
class FailShot : TestRule {
    override fun apply(base: Statement, d: Description): Statement = object : Statement() {
        override fun evaluate() {
            try { base.evaluate() } catch (e: Throwable) { runCatching { shoot("${d.testClass.simpleName}.${d.methodName}") }; throw e }
        }
    }

    private fun shoot(name: String) {
        val dir = System.getenv("DG_FAIL_SHOTS")?.takeIf { it.isNotBlank() } ?: return
        val g = Class.forName("android.view.WindowManagerGlobal").getMethod("getInstance").invoke(null)
        @Suppress("UNCHECKED_CAST")
        val views = (g.javaClass.getDeclaredField("mViews").apply { isAccessible = true }.get(g) as List<View>).filter { it.isShown && it.width > 0 && it.height > 0 }
        val main = views.firstOrNull() ?: return
        val bitmap = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888); val canvas = Canvas(bitmap)
        for (v in views) {
            val at = IntArray(2).also(v::getLocationOnScreen); val lp = v.layoutParams as? WindowManager.LayoutParams
            if (v !== main && lp != null && lp.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) canvas.drawColor(0x66000000)
            canvas.save(); canvas.translate(at[0].toFloat(), at[1].toFloat()); v.draw(canvas); canvas.restore()
        }
        File(dir).mkdirs(); File(dir, "$name.jpg").outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }
    }
}
