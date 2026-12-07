package com.karapp.drawguidance.ui.screens.sketch3d

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.karapp.drawguidance.content.model3d.Model3D
import com.karapp.drawguidance.content.model3d.Plane3
import com.karapp.drawguidance.content.model3d.PlaneSnap
import com.karapp.drawguidance.content.model3d.RenderOptions
import com.karapp.drawguidance.content.model3d.Renderer
import com.karapp.drawguidance.content.model3d.V3
import com.karapp.drawguidance.content.model3d.View3
import com.karapp.drawguidance.content.model3d.gl.GlOptions
import com.karapp.drawguidance.data.settings.Model3DPrefs
import com.karapp.drawguidance.ui.screens.model3d.Budget3D
import com.karapp.drawguidance.ui.screens.model3d.gl.Model3DGlView
import com.karapp.drawguidance.ui.theme.NeuTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

private data class SketchRender(val model: Model3D?, val selection: Set<String>, val size: IntSize, val interacting: Boolean, val quality: Int, val tick: Int, val style: Int = 0)

/**
 * v56 3B Çizim sahnesi: model ekran kartıyla ([Model3DGlView]) ya da yazılım çizicisiyle çizilir; üstte görünür çizim
 * düzlemi (ızgara, yatıklıkta uyarı rengi, Düzlem modunda taşıma tutamacı), çizilen izin önizlemesi, silgi ucu ve
 * seçili çizgilerin vurgusu. Jestler: kalem çizer; tek parmak döndürür (Parmakla çiz açıkken çizer, döndürme iki
 * parmağa geçer); iki parmak kaydırır ve yakınlaştırır; iki parmakla dokunma geri alır. Çizerken parmak bir süre
 * durursa iz düz çizgiye döner.
 */
@Composable
fun Sketch3DViewport(vm: Sketch3DViewModel, model: Model3D?, modifier: Modifier = Modifier) {
    val colors = NeuTheme.colors
    val gpu by vm.gpu.collectAsState()
    val quality by vm.quality.collectAsState()
    val tick by vm.renderTick.collectAsState()
    val mode by vm.mode.collectAsState()
    val tool by vm.tool.collectAsState()
    val plane by vm.plane.collectAsState()
    val selection by vm.selection.collectAsState()
    val fingerDraw by vm.fingerDraw.collectAsState()
    val color by vm.color.collectAsState()
    val sizePx by vm.size.collectAsState()
    val eraserDp by vm.eraserSize.collectAsState()
    val style by vm.style.collectAsState()
    val guideStyle by vm.guideStyle.collectAsState()
    val guideVisible by vm.guideVisible.collectAsState()
    val assistMode by vm.assist.collectAsState()
    val horizonOn by vm.horizon.collectAsState()
    val symmetry by vm.symmetry.collectAsState()
    var size by remember { mutableStateOf(IntSize.Zero) }
    var interacting by remember { mutableStateOf(false) }
    val drawPath = remember { mutableStateListOf<Offset>() }
    var straight by remember { mutableStateOf(false) }
    var eraserAt by remember { mutableStateOf<Offset?>(null) }
    /** v59 C2 kalemin tahmini sonraki konumu (önizleme). */
    var predictAt by remember { mutableStateOf<Offset?>(null) }
    // v58 B5 kalem havadayken fırça imleci
    var hoverAt by remember { mutableStateOf<Offset?>(null) }
    val currentMode by rememberUpdatedState(mode)
    val currentTool by rememberUpdatedState(tool)
    val currentFinger by rememberUpdatedState(fingerDraw)
    // v58 B6.3 yalnız bu katman
    val solo by vm.solo.collectAsState()
    val shown = model?.visibleLayers(solo)
    // v56 K9 madde 2: sahne arka planı temadan değil çizimden (yoksa kâğıt rengi): koyu temada siyah görünmez
    val bgColor = Color(shown?.scene?.background?.takeIf { it != 0 } ?: com.karapp.drawguidance.content.model3d.Sketch3Setup.PAPER)

    Box(modifier.fillMaxSize().onSizeChanged { size = it; vm.setViewport(it.width, it.height) }) {
        // v59 C4 gelişmiş karışım, kırpma ya da maske: yazılım çizici (GPU sabit karışımla yalnız 4 modu çizer)
        val needsSoftware = remember(shown) { shown != null && com.karapp.drawguidance.content.model3d.Layers3.needsSoftware(shown) }
        if (gpu && shown != null && !needsSoftware) {
            GpuSketch(vm, shown, selection, quality, tick, bgColor, style)
        } else {
            var image by remember { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(vm) {
                combine(combine(vm.model, vm.solo) { m, so -> m?.visibleLayers(so) }, vm.selection, combine(vm.renderTick, vm.style) { a, b -> a to b }, snapshotFlow { Triple(size, interacting, quality) }) { m, sel, tk, si ->
                    SketchRender(m, sel, si.first, si.second, si.third, tk.first, tk.second)
                }.collectLatest { req ->
                    val m = req.model ?: return@collectLatest
                    if (req.size.width <= 0 || req.size.height <= 0) return@collectLatest
                    val target = when (req.quality) {
                        Model3DPrefs.QUALITY_HIGH -> if (req.interacting) 520f else 1000f
                        Model3DPrefs.QUALITY_BALANCED -> if (req.interacting) 420f else 760f
                        else -> if (req.interacting) 320f else 560f
                    }
                    val k = min(1f, target * Budget3D.softwareScale / max(req.size.width, req.size.height))
                    val w = (req.size.width * k).toInt().coerceAtLeast(16)
                    val h = (req.size.height * k).toInt().coerceAtLeast(16)
                    image = withContext(Dispatchers.Default) {
                        val frame = Renderer.render(
                            m, View3.editor(m.camera, w, h),
                            RenderOptions(
                                textures = vm::texture,
                                supersample = if (req.interacting || req.quality == Model3DPrefs.QUALITY_FAST) 1 else 2,
                                bilinear = !req.interacting,
                                shadow = if (req.interacting) false else null,
                                selectedParts = req.selection,
                                selectedPart = req.selection.firstOrNull { id -> m.parts.any { it.id == id } },
                                style = req.style,
                            ),
                        )
                        Bitmap.createBitmap(frame.color, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
                    }
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val bg = shown?.scene?.background ?: 0
                drawRect(if (bg != 0) Color(bg) else bgColor)
                image?.let { img -> drawImage(img, dstOffset = IntOffset.Zero, dstSize = IntSize(size.width, size.height), filterQuality = FilterQuality.Low) }
            }
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("sketch3d_viewport")
                // v58 B5 havadaki kalem: fırça boyunda imleç (olaylar tüketilmez)
                .pointerInput(vm) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val c = e.changes.firstOrNull() ?: continue
                            val pen = c.type == PointerType.Stylus || c.type == PointerType.Eraser
                            hoverAt = when {
                                !pen || c.pressed || e.type == androidx.compose.ui.input.pointer.PointerEventType.Exit -> null
                                e.type == androidx.compose.ui.input.pointer.PointerEventType.Move ||
                                    e.type == androidx.compose.ui.input.pointer.PointerEventType.Enter -> c.position
                                else -> hoverAt
                            }
                        }
                    }
                }
                .pointerInput(vm) {
                    val slop = viewConfiguration.touchSlop
                    val radius = 22.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        hoverAt = null
                        // v59 C3 simetri merkezi yerleştirme: dokunuş merkezi taşır, çizim yapılmaz
                        if (vm.pickingCenter.value) {
                            vm.setSymmetryCenterAt(down.position.x, down.position.y)
                            down.consume()
                            return@awaitEachGesture
                        }
                        val m = currentMode
                        // v58 B5: kalem ayarları (tanıma kapalıysa kalem parmak gibi çizer), silgi ucu ve yan tuş
                        val pen = Sketch3Pen.Settings(
                            com.karapp.drawguidance.platform.Stylus.penFeatures, com.karapp.drawguidance.platform.Stylus.pressure.value,
                            com.karapp.drawguidance.platform.Stylus.tilt.value, com.karapp.drawguidance.platform.Stylus.sideButtonErases.value,
                        )
                        val raw0 = currentEvent.motionEvent
                        val eraserTip = down.type == PointerType.Eraser
                        val stylus = down.type == PointerType.Stylus || eraserTip
                        val side = stylus && raw0 != null && com.karapp.drawguidance.platform.Stylus.sideButton(raw0)
                        val t = if (m == SketchMode.DRAW && stylus) Sketch3Pen.toolFor(currentTool, eraserTip, side, pen) else currentTool
                        if (stylus) vm.stylusSeen()
                        val penInput = stylus || currentFinger
                        val drawing = m == SketchMode.DRAW && penInput
                        // Kalemle çizerken avuç ve öteki parmaklar yok sayılır
                        val penDrawing = drawing && stylus
                        val penId = down.id
                        val start = down.position
                        var prev = start
                        var moved = false
                        var multi = false
                        var multiMoved = false
                        val multiStart = System.currentTimeMillis()
                        var live = false
                        var planeDrag = false
                        var orbitDrag = false
                        interacting = true
                        drawPath.clear(); straight = false
                        val xy = ArrayList<Float>()
                        val pressures = ArrayList<Float>()
                        val tilts = ArrayList<Float>()
                        val orients = ArrayList<Float>()
                        var lastMoveAt = System.currentTimeMillis()
                        var lastMovePos = start
                        val eraserR = vm.eraserSize.value * density
                        fun addPoint(p: Offset, pressure: Float, tilt: Float = 0f, orient: Float = 0f) {
                            xy += p.x; xy += p.y; pressures += pressure; tilts += tilt; orients += orient
                            drawPath += p
                        }
                        /** Kalem değerleri ham olaydan ([history] < 0: son konum); ham olay yoksa Compose basıncı. */
                        fun penAt(raw: android.view.MotionEvent?, history: Int, fallback: Float): Triple<Float, Float, Float> {
                            val idx = raw?.let { com.karapp.drawguidance.platform.Stylus.stylusIndex(it) } ?: -1
                            val pr = if (raw != null && idx >= 0) com.karapp.drawguidance.platform.Stylus.pressureOf(raw, idx, history) else fallback
                            val ti = if (raw != null && idx >= 0) com.karapp.drawguidance.platform.Stylus.tiltOf(raw, idx, history) else 0f
                            val or = if (raw != null && idx >= 0) com.karapp.drawguidance.platform.Stylus.orientOf(raw, idx, history) else 0f
                            return Triple(Sketch3Pen.pressure(pr, stylus, pen), Sketch3Pen.tilt(ti, stylus, pen), Sketch3Pen.orient(or, stylus, pen))
                        }
                        val tracing = t == SketchTool.PEN || t == SketchTool.FILL || t == SketchTool.PAINT
                        if (drawing && tracing) {
                            val (pr, ti, ori) = penAt(raw0, -1, down.pressure)
                            addPoint(start, if (t == SketchTool.PEN || t == SketchTool.PAINT) pr else 1f, ti, ori)
                        }
                        if (drawing && t == SketchTool.ERASER) { vm.beginErase(); vm.eraseAt(start.x, start.y, eraserR); eraserAt = start }
                        if (drawing && t == SketchTool.SMUDGE) { vm.beginSmudge(); vm.smudgeAt(start.x, start.y, eraserR); eraserAt = start }
                        // Düzlem modunda düzlemin merkez tutamacından başlayan sürükleme düzlemi kaydırır
                        val grabbedPlane = m == SketchMode.PLANE && vm.currentView()?.let { v ->
                            val s = v.project(vm.plane.value.origin)
                            s[3] > 0f && (Offset(s[0], s[1]) - start).getDistance() < radius * 1.6f
                        } == true
                        val grabbedSel = m == SketchMode.SELECT && vm.selection.value.isNotEmpty() && vm.onSelection(start.x, start.y, radius)
                        while (true) {
                            val e = withTimeoutOrNull(120) { awaitPointerEvent() }
                            if (e == null) {
                                // Parmak kalemle durdu: düz çizgi
                                if (drawing && t == SketchTool.PEN && moved && !straight && xy.size >= 6 && System.currentTimeMillis() - lastMoveAt > HOLD_MS) {
                                    straight = true
                                    val first = drawPath.first(); val last = drawPath.last()
                                    drawPath.clear(); drawPath += first; drawPath += last
                                }
                                continue
                            }
                            val pressed = e.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            // v58 B5 avuç reddi: kalem kalkınca çizgi biter, öteki dokunuşlar yok sayılır
                            if (penDrawing && pressed.none { it.id == penId }) break
                            if (Sketch3Pen.palmRejects(penDrawing, pressed.size)) e.changes.filter { it.id != penId }.forEach { it.consume() }
                            if (!penDrawing && pressed.size >= 2) {
                                if (!multi) {
                                    if (live) { vm.endLive(); live = false }
                                    drawPath.clear(); xy.clear(); pressures.clear(); eraserAt = null
                                }
                                multi = true
                                val zoom = e.calculateZoom()
                                val pan = e.calculatePan()
                                if (pan.getDistance() > 0.5f || zoom != 1f) multiMoved = true
                                // Parmakla çizimde iki parmak döndürür; öteki durumlarda kaydırır
                                if (m == SketchMode.DRAW && currentFinger) vm.orbit(-pan.x * ORBIT, pan.y * ORBIT) else vm.pan(pan.x, pan.y)
                                if (zoom != 1f) vm.zoom(zoom)
                                e.changes.forEach { it.consume() }
                                continue
                            }
                            if (multi) continue
                            val c = if (penDrawing) pressed.first { it.id == penId } else pressed[0]
                            if (c.type == PointerType.Stylus) vm.stylusSeen()
                            val d = c.position - prev
                            prev = c.position
                            if (!moved && (c.position - start).getDistance() > slop) {
                                moved = true
                                when {
                                    drawing -> {}
                                    grabbedPlane -> planeDrag = true
                                    grabbedSel -> { vm.beginLive(); live = true }
                                    else -> orbitDrag = true
                                }
                            }
                            if (!moved) continue
                            c.consume()
                            if ((c.position - lastMovePos).getDistance() > 3f) { lastMoveAt = System.currentTimeMillis(); lastMovePos = c.position }
                            when {
                                orbitDrag -> vm.orbit(-d.x * ORBIT, d.y * ORBIT)
                                planeDrag -> vm.dragPlane(d.y)
                                live -> when (vm.xform.value) {
                                    SketchXform.MOVE -> vm.moveSelectedBy(d.x, d.y)
                                    SketchXform.ROTATE -> vm.rotateSelected(d.x * 0.5f)
                                    SketchXform.SCALE -> vm.scaleSelected(kotlin.math.exp((d.x - d.y) / 260f))
                                }
                                drawing && t == SketchTool.FILL -> addPoint(c.position, 1f)
                                drawing && t == SketchTool.PAINT -> addPoint(c.position, penAt(e.motionEvent, -1, c.pressure).first)
                                drawing && t == SketchTool.PEN -> if (!straight) {
                                    // v58 B5 ara noktalar: hızlı kalemde olayın geçmiş noktaları da (basınç, eğim, yön)
                                    val raw = e.motionEvent
                                    val history = c.historical
                                    val same = raw != null && raw.historySize == history.size
                                    history.forEachIndexed { h, sample ->
                                        val (pr, ti, ori) = penAt(raw, if (same) h else -1, c.pressure)
                                        addPoint(sample.position, pr, ti, ori)
                                    }
                                    val (pr, ti, ori) = penAt(raw, -1, c.pressure)
                                    addPoint(c.position, pr, ti, ori)
                                    // v59 C2 hareket tahmini: bir kare ilerisi önizlemede
                                    predictAt = Sketch3Pen.predict(drawPath.takeLast(2).map { it.x }, drawPath.takeLast(2).map { it.y })?.let { Offset(it.first, it.second) }
                                } else {
                                    drawPath.clear(); drawPath += Offset(xy[0], xy[1]); drawPath += c.position
                                    xy += c.position.x; xy += c.position.y; pressures += 1f; tilts += 0f; orients += 0f
                                }
                                drawing && t == SketchTool.ERASER -> { vm.eraseAt(c.position.x, c.position.y, eraserR); eraserAt = c.position }
                                drawing && t == SketchTool.SMUDGE -> { vm.smudgeAt(c.position.x, c.position.y, eraserR); eraserAt = c.position }
                            }
                        }
                        interacting = false
                        eraserAt = null
                        predictAt = null
                        if (drawing && t == SketchTool.ERASER) vm.endErase()
                        if (drawing && t == SketchTool.SMUDGE) vm.endSmudge()
                        if (live) vm.endLive()
                        if (planeDrag) vm.endPlaneDrag()
                        // İki parmakla kısa dokunma: geri al
                        if (multi && !multiMoved && System.currentTimeMillis() - multiStart < 350) vm.undo()
                        if (!moved && !multi) when (m) {
                            SketchMode.PLANE -> vm.snapPlaneAt(start.x, start.y, radius)
                            SketchMode.SELECT -> vm.tapSelect(start.x, start.y, radius)
                            else -> {}
                        }
                        // v56 aşama 12 dolgu: dokunma kapalı çizginin içini, sürükleme kementi doldurur
                        if (drawing && t == SketchTool.FILL && !multi) { if (!moved) vm.fillAt(start.x, start.y) else vm.fillLasso(xy.toFloatArray()) }
                        // v58 B7.3 modelin yüzeyine boyama (dokunma tek damga ya da doldurma)
                        if (drawing && t == SketchTool.PAINT && !multi && xy.size >= 2) {
                            vm.paintStroke(xy.toFloatArray(), pressures.takeIf { l -> l.any { it != 1f } }?.toFloatArray())
                        }
                        if (drawing && t == SketchTool.PEN && !multi && xy.size >= 4) {
                            val anyStylus = pressures.any { it != 1f }
                            vm.finishStroke(
                                xy.toFloatArray(), if (anyStylus) pressures.toFloatArray() else null, straight,
                                tilts = tilts.takeIf { l -> l.any { it != 0f } }?.toFloatArray(),
                                orients = orients.takeIf { l -> l.any { it != 0f } }?.toFloatArray(),
                            )
                        }
                        drawPath.clear(); straight = false
                    }
                },
        ) {
            val view = vm.currentView() ?: return@Canvas
            val m = shown ?: return@Canvas
            if (mode == SketchMode.DRAW || mode == SketchMode.PLANE) drawPlane(view, plane, vm.planeHalf(), colors.accent, mode == SketchMode.PLANE)
            // v59 C3 kılavuzlar: ızgara/izometrik çizgiler, ufuk, simetri merkezi
            run {
                @Suppress("UNUSED_VARIABLE") val dep = Triple(guideStyle, guideVisible, assistMode) to Triple(horizonOn, symmetry, tick)
                val gl = vm.guideScreenLines()
                if (gl.isNotEmpty()) {
                    val gc = Color(guideStyle.color).copy(alpha = guideStyle.opacity)
                    val gw = guideStyle.width.dp.toPx()
                    for (i in 0 until gl.size / 4) drawLine(gc, Offset(gl[4 * i], gl[4 * i + 1]), Offset(gl[4 * i + 2], gl[4 * i + 3]), gw)
                }
                vm.horizonLine()?.let { h ->
                    drawLine(Color(0xFFFF7043), Offset(h[0], h[1]), Offset(h[2], h[3]), 1.5.dp.toPx())
                }
                vm.symmetryCenterOnScreen()?.let { c ->
                    val r = 7.dp.toPx()
                    drawCircle(Color.White, r + 1.5.dp.toPx(), c, style = Stroke(width = 1.5.dp.toPx()))
                    drawCircle(colors.accent, r, c, style = Stroke(width = 2.dp.toPx()))
                    drawLine(colors.accent, c - Offset(r * 1.6f, 0f), c + Offset(r * 1.6f, 0f), 1.dp.toPx())
                    drawLine(colors.accent, c - Offset(0f, r * 1.6f), c + Offset(0f, r * 1.6f), 1.dp.toPx())
                }
            }
            if (selection.isNotEmpty()) drawSelectedStrokes(m, view, selection, colors.accent)
            if (drawPath.size >= 2) {
                val path = Path().apply { moveTo(drawPath[0].x, drawPath[0].y); for (i in 1 until drawPath.size) lineTo(drawPath[i].x, drawPath[i].y) }
                if (tool == SketchTool.FILL) {
                    path.close()
                    drawPath(path, Color(color), alpha = 0.3f)
                    drawPath(path, Color(color), style = Stroke(width = 2.dp.toPx()))
                } else {
                    drawPath(path, Color(color), style = Stroke(width = sizePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    predictAt?.let { p -> drawLine(Color(color).copy(alpha = 0.55f), drawPath.last(), p, sizePx, StrokeCap.Round) }
                    // v58 B4.3 simetri kopyalarının canlı önizlemesi
                    vm.symmetryPreview(drawPath.toList()).forEach { c ->
                        if (c.size < 2) return@forEach
                        val cp = Path().apply { moveTo(c[0].x, c[0].y); for (i in 1 until c.size) lineTo(c[i].x, c[i].y) }
                        drawPath(cp, Color(color).copy(alpha = 0.6f), style = Stroke(width = sizePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
            // v58 B5 havadaki kalemin imleci: silgide silgi boyu, fırçada çizgi kalınlığı
            hoverAt?.let { p ->
                val r = if (tool == SketchTool.ERASER) eraserDp.dp.toPx() else (sizePx / 2f).coerceAtLeast(2.dp.toPx())
                drawCircle(Color.White, r + 1.dp.toPx(), p, style = Stroke(width = 1.5.dp.toPx()))
                drawCircle(Color(color), r, p, style = Stroke(width = 1.dp.toPx()))
            }
            eraserAt?.let { p ->
                val r = eraserDp.dp.toPx()
                drawCircle(Color.White, r, p, alpha = 0.5f)
                drawCircle(Color(0xFFE53935), r, p, style = Stroke(width = 2.dp.toPx()))
            }
            // Eksen göstergesi (sol alt)
            val o = Offset(32.dp.toPx(), this.size.height - 32.dp.toPx())
            val len = 20.dp.toPx()
            listOf(V3(1f, 0f, 0f) to Color(0xFFE53935), V3(0f, 1f, 0f) to Color(0xFF43A047), V3(0f, 0f, 1f) to Color(0xFF1E88E5)).forEach { (a, col) ->
                drawLine(col, o, o + Offset(a dot view.right, a dot view.down) * len, 3.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

/** Çizim düzlemi: yarı saydam dolgu, ızgara ve kenar; yatıksa uyarı rengi. Düzlem modunda merkez tutamacı. */
private fun DrawScope.drawPlane(view: View3, plane: Plane3, half: Float, accent: Color, handles: Boolean) {
    val tilted = PlaneSnap.tooTilted(plane, view)
    val col = if (tilted) Color(0xFFFF8F00) else accent
    val s = FloatArray(4)
    fun p(w: V3): Offset? { view.project(w.x, w.y, w.z, s); return if (s[3] > 0f) Offset(s[0], s[1]) else null }
    val corners = listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f).map { (a, b) -> p(plane.world(a * half, b * half)) ?: return }
    val path = Path().apply { moveTo(corners[0].x, corners[0].y); corners.drop(1).forEach { lineTo(it.x, it.y) }; close() }
    drawPath(path, col.copy(alpha = 0.07f))
    val step = when { half > 6f -> 1f; half > 2.5f -> 0.5f; else -> 0.25f }
    for ((a, b) in PlaneSnap.grid(plane, half, step)) {
        val pa = p(a) ?: continue; val pb = p(b) ?: continue
        drawLine(col.copy(alpha = 0.22f), pa, pb, 1.dp.toPx())
    }
    drawPath(path, col.copy(alpha = 0.8f), style = Stroke(width = 2.dp.toPx()))
    if (handles) {
        val c = p(plane.origin) ?: return
        val n = p(plane.origin + plane.normal * (half * 0.35f))
        if (n != null) drawLine(col, c, n, 3.dp.toPx(), StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx())))
        drawCircle(Color.White, 13.dp.toPx(), c)
        drawCircle(col, 10.dp.toPx(), c)
    }
}

private fun DrawScope.drawSelectedStrokes(m: Model3D, view: View3, selection: Set<String>, accent: Color) {
    val s = FloatArray(4)
    for (st in m.strokes) {
        if (st.id !in selection || st.count < 2) continue
        val path = Path()
        var started = false
        for (i in 0 until st.count) {
            view.project(st.points[3 * i], st.points[3 * i + 1], st.points[3 * i + 2], s)
            if (s[3] <= 0f) { started = false; continue }
            if (!started) { path.moveTo(s[0], s[1]); started = true } else path.lineTo(s[0], s[1])
        }
        drawPath(path, accent.copy(alpha = 0.45f), style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun GpuSketch(vm: Sketch3DViewModel, model: Model3D, selection: Set<String>, quality: Int, tick: Int, clear: Color, style: Int) {
    val density = LocalDensity.current.density
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val samples = when (quality) { Model3DPrefs.QUALITY_HIGH -> 4; Model3DPrefs.QUALITY_BALANCED -> 2; else -> 0 }
    val scale = if (quality == Model3DPrefs.QUALITY_FAST) 0.75f else 1f
    key(quality) {
        val holder = remember { arrayOfNulls<Model3DGlView>(1) }
        // İlk kare çizilene dek yüzey siyah görünmesin diye üstte arka plan rengi durur
        var ready by remember { mutableStateOf(false) }
        AndroidView(
            factory = { ctx -> Model3DGlView(ctx, samples, scale, vm::gpuFailed, vm::gpuName).also { holder[0] = it; it.onFirstFrame = { ready = true } } },
            modifier = Modifier.fillMaxSize(),
            update = { v ->
                v.submit(
                    Model3DGlView.Scene(
                        model,
                        GlOptions(
                            textures = vm::texture,
                            clearColor = clear.toArgb(),
                            selected = selection.filter { id -> model.parts.any { it.id == id } }.toSet(),
                            primary = selection.firstOrNull { id -> model.parts.any { it.id == id } },
                            lineScale = max(1f, density * 0.6f) * scale,
                            style = style,
                        ),
                    ),
                )
                if (tick < 0) v.requestRender()
            },
        )
        if (!ready) androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawRect(clear) }
        DisposableEffect(lifecycle) {
            val observer = LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_PAUSE -> holder[0]?.onPause()
                    Lifecycle.Event.ON_RESUME -> holder[0]?.onResume()
                    else -> {}
                }
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
    }
}

private const val ORBIT = 0.4f
private const val HOLD_MS = 450L
