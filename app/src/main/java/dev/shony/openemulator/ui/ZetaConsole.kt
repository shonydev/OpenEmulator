@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package dev.shony.openemulator.ui

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.swordfish.libretrodroid.GLRetroView
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

private val Ink = Color(0xFF0B0C0E)
private val Cap = Color(0xFF2E3135)
private val Glyph = Color(0xFFE3E5E8)
private val Label = Color(0xFF46484B)
private val capBrush = Brush.verticalGradient(listOf(Color(0xFF43474D), Cap, Color(0xFF26282C)))

private data class Style(val x: Float = 0f, val y: Float = 0f, val scale: Float = 1f)
private val names = listOf("Cruceta", "Joystick", "L", "R", "A", "B", "Start", "Select", "Inicio")

@Composable
fun ZetaConsole(view: GLRetroView, title: String, onMenu: () -> Unit, onKey: (Int, Boolean) -> Unit) {
    val prefs = LocalContext.current.getSharedPreferences("controls", Context.MODE_PRIVATE)
    var joystick by remember { mutableStateOf(prefs.getBoolean("joystick", false)) }
    var editor by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("Cruceta") }
    val styles = remember {
        mutableStateMapOf<String, Style>().apply {
            names.forEach { n ->
                val v = prefs.getString(n, null)?.split(",")?.map { it.toFloat() }
                put(n, if (v == null) Style() else Style(v[0], v[1], v[2]))
            }
        }
    }
    fun update(name: String, s: Style) {
        styles[name] = s
        prefs.edit().putString(name, "${s.x},${s.y},${s.scale}").apply()
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Ink)) {
        val land = maxWidth >= maxHeight
        // Unidades = píxeles de la imagen de referencia (2340 x 1080).
        val u = if (land) min(maxWidth.value / 2340f, maxHeight.value / 1080f)
                else min(maxWidth.value / 1080f, maxHeight.value / 1900f)
        val w = maxWidth.value / u
        val h = maxHeight.value / u
        val dx = w - 2340f
        val cx = dx / 2
        val cy = (h - 1080f) / 2

        fun box(x: Float, y: Float, bw: Float, bh: Float) =
            Modifier.offset((x * u).dp, (y * u).dp).size((bw * u).dp, (bh * u).dp)
        fun control(name: String, x: Float, y: Float, bw: Float, bh: Float): Modifier {
            val s = styles.getValue(name)
            return Modifier.offset((x * u - bw * u * (s.scale - 1) / 2 + s.x).dp, (y * u - bh * u * (s.scale - 1) / 2 + s.y).dp)
                .size((bw * u * s.scale).dp, (bh * u * s.scale).dp)
        }

        Shell(u)

        // Marco y pantalla (3:2, la vista del juego no cambia).
        val bx = if (land) 548f + cx else 0f
        val by = if (land) 73f + cy else 20f
        val bw = if (land) 1244f else 1080f
        val bh = if (land) 933f else 880f
        Box(box(bx, by, bw, bh).clip(RoundedCornerShape((48 * u).dp)).background(Color(0xFF1B1C1D))
            .padding((12 * u).dp, (7 * u).dp, (12 * u).dp, (18 * u).dp).clip(RoundedCornerShape((40 * u).dp)).background(Color(0xFF0D0D0E))
            .border((4 * u).dp, Color(0xFF3A3B3D), RoundedCornerShape((40 * u).dp)))
        val sx = bx + if (land) 50f else 40f
        val sy = by + 45f
        val sw = if (land) 1144f else 1000f
        AndroidView(factory = { view }, modifier = box(sx, sy, sw, sw * 2 / 3).background(Color.Black))

        val fy = by + bh - 98f
        val fx = bx + bw / 2 - 1170f
        Pill(box(fx + 764, fy, 188f, 58f), u, Icons.Filled.Save, "Save 1", Glyph)
        Pill(box(fx + 1026, fy, 150f, 58f), u, Icons.Outlined.KeyboardDoubleArrowRight, "1×", Color(0xFFB4B8BC))
        Pill(box(fx + 1205, fy, 109f, 58f).clickable { editor = !editor }, u, Icons.Outlined.Smartphone, null, Color(0xFFB4B8BC), "Personalizar controles")
        Pill(box(fx + 1387, fy, 190f, 58f), u, Icons.Filled.FileDownload, "Load 1", Color(0xFF72777C))

        // Posiciones: horizontal / vertical.
        val low = h - 1900f
        fun pos(lx: Float, ly: Float, px: Float, py: Float, right: Boolean = false) =
            if (land) Offset(lx + if (right) dx else 0f, ly + cy) else Offset(px, py + low)

        val l = pos(159f, 106f, 60f, 960f)
        Cap(control("L", l.x, l.y, 255f, 97f), "L", KeyEvent.KEYCODE_BUTTON_L1, onKey)
        val r = pos(1956f, 106f, 765f, 960f, true)
        Cap(control("R", r.x, r.y, 256f, 97f), "R", KeyEvent.KEYCODE_BUTTON_R1, onKey)
        val a = pos(2018f, 303f, 840f, 1150f, true)
        Cap(control("A", a.x, a.y, 173f, 173f), "A", KeyEvent.KEYCODE_BUTTON_A, onKey, true)
        val b = pos(1846f, 472f, 650f, 1320f, true)
        Cap(control("B", b.x, b.y, 173f, 173f), "B", KeyEvent.KEYCODE_BUTTON_B, onKey, true)
        val d = pos(145f, 312f, 60f, 1140f)
        if (joystick) Direction(control("Joystick", d.x, d.y, 365f, 365f), true, onKey)
        else Direction(control("Cruceta", d.x, d.y, 365f, 365f), false, onKey)

        val home = pos(383f, 842f, 486f, 1720f)
        Box(control("Inicio", home.x, home.y, 108f, 77f).raised(RoundedCornerShape((26 * u).dp), u)
            .clickable(onClick = onMenu), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Home, "Menú", Modifier.fillMaxSize(.7f), tint = Glyph)
        }
        val st = pos(1851f, 788f, 700f, 1600f, true)
        Small(control("Start", st.x, st.y, 200f, 55f), "START", KeyEvent.KEYCODE_BUTTON_START, onKey)
        val se = pos(1851f, 921f, 200f, 1600f, true)
        Small(control("Select", se.x, se.y, 200f, 55f), "SELECT", KeyEvent.KEYCODE_BUTTON_SELECT, onKey)

        val led = pos(1856f, 243f, 480f, 990f, true)
        Canvas(box(led.x, led.y, 37f, 37f)) {
            drawCircle(Color(0xFF55585A))
            drawCircle(Brush.radialGradient(listOf(Color(0xFF3F6B45), Color(0xFF12241A))), size.width * .41f)
            drawCircle(Color(0x99CFE8D2), size.width * .09f, center * .72f)
        }
        Text("POWER", box(led.x + 49, led.y + 6, 120f, 36f), Label, fontSize = text(22f, u), fontWeight = FontWeight.Medium, maxLines = 1)
        val sp = pos(205f, 902f, 60f, 1720f)
        Canvas(box(sp.x, sp.y, 112f, 78f)) {
            val k = size.width / 112f
            listOf(12f, 3f, 0f, 3f, 9f).forEachIndexed { i, inset ->
                drawRoundRect(Color(0xFF25272A), Offset(inset * k, i * 17f * k),
                    Size((112f - 2 * inset) * k, 9f * k), CornerRadius(5f * k))
            }
        }

        if (editor) Surface(Modifier.align(Alignment.Center).width(300.dp).fillMaxHeight(if (land) .96f else .6f),
            shape = RoundedCornerShape(20.dp), color = Color(0xF2202327), contentColor = Glyph) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text("Personalizar controles", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "Cruceta", true to "Joystick").forEach { (mode, n) ->
                        FilterChip(joystick == mode, { joystick = mode; selected = n
                            prefs.edit().putBoolean("joystick", mode).apply() }, { Text(n) })
                    }
                }
                var open by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton({ open = true }) { Text("Ajustar: $selected") }
                    DropdownMenu(open, { open = false }) {
                        names.forEach { n -> DropdownMenuItem({ Text(n) }, { selected = n; open = false }) }
                    }
                }
                val s = styles.getValue(selected)
                Text("Tamaño ${(s.scale * 100).toInt()} %")
                Slider(s.scale, { update(selected, s.copy(scale = it)) }, valueRange = .6f..1.5f)
                Text("Horizontal ${s.x.toInt()}")
                Slider(s.x, { update(selected, s.copy(x = it)) }, valueRange = -120f..120f)
                Text("Vertical ${s.y.toInt()}")
                Slider(s.y, { update(selected, s.copy(y = it)) }, valueRange = -120f..120f)
                Row {
                    TextButton({ update(selected, Style()) }) { Text("Restablecer") }
                    TextButton({ editor = false }) { Text("Listo") }
                }
            }
        }
    }
}

@Composable
private fun text(px: Float, u: Float) = with(LocalDensity.current) { (px * u).dp.toSp() }

@Composable
private fun Shell(u: Float) = Canvas(Modifier.fillMaxSize()) {
    val k = u * density
    val radius = CornerRadius(160f * k)
    val outline = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius)) }
    drawPath(outline, Color(0xFFDEDEDA))
    clipPathShell(outline) {
        val random = Random(7)
        repeat(9000) {
            drawCircle(if (it % 2 == 0) Color(0x18FFFFFF) else Color(0x0C000000), 2f * k,
                Offset(random.nextFloat() * size.width, random.nextFloat() * size.height))
        }
        for (i in 1..10) drawRoundRect(Color(0x0D000000), cornerRadius = radius, style = Stroke(i * 7f * k))
    }
}

private fun DrawScope.clipPathShell(path: Path, block: DrawScope.() -> Unit) =
    drawContext.canvas.run { save(); clipPath(path); block(); restore() }

private fun Modifier.raised(shape: Shape, u: Float) = shadow((8 * u).dp, shape)
    .background(Ink, shape).padding((5 * u).dp).background(capBrush, shape)
    .border((3 * u).dp, Brush.verticalGradient(listOf(Color(0xFF8A8F95), Color(0xFF34373B))), shape)

@Composable
private fun Pill(modifier: Modifier, u: Float, icon: ImageVector, label: String?, tint: Color, description: String? = null) {
    Row(modifier.clip(CircleShape).background(Color(0xFF282C30)).border((2 * u).dp, Color(0xFF3B4045), CircleShape),
        Arrangement.Center, Alignment.CenterVertically) {
        Icon(icon, description, Modifier.size((36 * u).dp), tint = tint)
        if (label != null) Text(label, Modifier.padding(start = (14 * u).dp), tint, fontSize = text(31f, u), maxLines = 1)
    }
}

/** L, R, A y B con letras de trazo redondeado. */
@Composable
private fun Cap(modifier: Modifier, label: String, key: Int, onKey: (Int, Boolean) -> Unit, round: Boolean = false) {
    var down by remember { mutableStateOf(false) }
    Canvas(modifier.semantics { contentDescription = label }.pointerInteropFilter { e ->
        press(e)?.let { down = it; onKey(key, it) }
        true
    }) {
        val k = size.width / if (round) 173f else 256f
        val corner = CornerRadius(if (round) size.width / 2 else 34f * k)
        fun layer(inset: Float, brush: Brush, dy: Float = 0f, style: Stroke? = null) =
            drawRoundRect(brush, Offset(inset * k, inset * k + dy * k),
                Size(size.width - 2 * inset * k, size.height - 2 * inset * k), corner,
                style = style ?: androidx.compose.ui.graphics.drawscope.Fill)
        layer(0f, SolidColor(Color(0x40000000)), 6f)
        layer(0f, SolidColor(Ink))
        layer(6f, if (down) SolidColor(Color(0xFF1D1F22)) else capBrush)
        layer(8f, Brush.verticalGradient(listOf(Color(0xFF7D8288), Color(0xFF303338))), style = Stroke(3f * k))
        val gw = if (label == "A") 48f else if (label == "L") 24f else 36f
        val gh = if (round) 58f else 40f
        val x = (size.width / k - gw) / 2
        val y = (size.height / k - gh) / 2
        val p = Path()
        fun m(a: Float, b: Float) = p.moveTo(x + a * gw, y + b * gh)
        fun t(a: Float, b: Float) = p.lineTo(x + a * gw, y + b * gh)
        fun bowl(top: Float, bottom: Float) {
            m(0f, top); t(.6f, top)
            p.cubicTo(x + 1.1f * gw, y + top * gh, x + 1.1f * gw, y + bottom * gh, x + .6f * gw, y + bottom * gh)
            t(0f, bottom)
        }
        when (label) {
            "L" -> { m(0f, 0f); t(0f, 1f); t(1f, 1f) }
            "A" -> { m(0f, 1f); t(.5f, 0f); t(1f, 1f); m(.18f, .66f); t(.82f, .66f) }
            "B" -> { m(0f, 0f); t(0f, 1f); bowl(0f, .47f); bowl(.47f, 1f) }
            else -> { m(0f, 1f); t(0f, 0f); bowl(0f, .53f); m(.55f, .53f); t(1f, 1f) }
        }
        scale(k, Offset.Zero) {
            drawPath(p, Glyph, style = Stroke(if (round) 10f else 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun Small(modifier: Modifier, label: String, key: Int, onKey: (Int, Boolean) -> Unit) {
    BoxWithConstraints(modifier.pointerInteropFilter { e -> press(e)?.let { onKey(key, it) }; true }) {
        val u = maxWidth.value / 200f
        Box(Modifier.size(maxHeight).raised(CircleShape, u))
        Text(label, Modifier.align(Alignment.CenterStart).padding(start = (77 * u).dp), Label,
            fontSize = text(25f, u), fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Cruceta o joystick sobre la misma base circular; ambos envían las teclas DPAD. */
@Composable
private fun Direction(modifier: Modifier, stick: Boolean, onKey: (Int, Boolean) -> Unit) {
    var mask by remember { mutableIntStateOf(0) }
    var knob by remember { mutableStateOf(Offset.Zero) }
    val keys = listOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT)
    fun send(next: Int) {
        keys.forEachIndexed { i, key ->
            if ((mask xor next) and (1 shl i) != 0) onKey(key, next and (1 shl i) != 0)
        }
        mask = next
    }
    // Suelta las teclas si se cambia de control mientras está presionado.
    DisposableEffect(Unit) { onDispose { send(0) } }
    var side by remember { mutableFloatStateOf(1f) }
    Canvas(modifier.semantics { contentDescription = if (stick) "Joystick" else "Cruceta" }
        .pointerInteropFilter { e ->
            if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) {
                knob = Offset.Zero
                send(0)
            } else {
                val x = e.x / side * 365f - 182.5f
                val y = e.y / side * 365f - 182.5f
                val dead = if (stick) 50f else 47f
                var next = 0
                if (y < -dead) next = 1
                if (y > dead) next = 2
                if (x < -dead) next = next or 4
                if (x > dead) next = next or 8
                val far = hypot(x, y)
                knob = Offset(x, y) * if (far > 70f) 70f / far else 1f
                send(next)
            }
            true
        }) {
        side = size.width
        scale(size.width / 365f, Offset.Zero) {
            val c = Offset(182.5f, 182.5f)
            val rim = Brush.verticalGradient(listOf(Color(0xFF777C82), Color(0xFF1A1C1F)), 0f, 365f)
            drawCircle(Color(0x40000000), 182f, c + Offset(0f, 6f))
            drawCircle(Ink, 182f, c)
            drawCircle(rim, 174f, c)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF2B2E32), Color(0xFF141518)), c, 172f), 170f, c)
            drawCircle(Color(0x22FFFFFF), 158f, c, style = Stroke(2f))
            if (stick) {
                val k = c + knob
                drawCircle(Color(0xFF08090A), 112f, c)
                drawCircle(Color(0x66000000), 102f, k + Offset(0f, 14f))
                drawCircle(Ink, 102f, k)
                drawCircle(capBrush, 96f, k)
                drawCircle(rim, 94f, k, style = Stroke(3f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF17191C), Cap), k, 60f), 60f, k)
                drawCircle(Color(0x33FFFFFF), 62f, k, style = Stroke(2f))
            } else {
                fun arm(l: Float, t: Float, r: Float, b: Float) =
                    Path().apply { addRoundRect(RoundRect(l, t, r, b, CornerRadius(16f))) }
                val cross = Path.combine(PathOperation.Union, arm(130f, 28f, 234f, 333f), arm(30f, 125f, 336f, 233f))
                drawPath(cross, Color(0xFF111215), style = Stroke(9f))
                drawPath(cross, capBrush)
                drawPath(cross, rim, style = Stroke(3f))
                drawCircle(Brush.radialGradient(listOf(Color(0xFF17191C), Color.Transparent), c - Offset(0f, 3f), 55f), 55f, c - Offset(0f, 3f))
            }
            // Flechas: en la cruceta sobre los brazos, en el joystick sobre el aro.
            val tip = if (stick) 160f else 129f
            listOf(0f, 90f, 180f, 270f).forEach { angle ->
                drawContext.canvas.save()
                drawContext.canvas.translate(c.x, if (stick) c.y else c.y - 2.5f)
                drawContext.canvas.rotate(angle)
                val arrow = Path().apply {
                    val half = if (stick) 13f else 22f
                    moveTo(0f, -tip); lineTo(half, -tip + half); lineTo(-half, -tip + half); close()
                }
                drawPath(arrow, Glyph)
                drawPath(arrow, Glyph, style = Stroke(8f, join = StrokeJoin.Round))
                drawContext.canvas.restore()
            }
        }
    }
}

private fun press(e: MotionEvent): Boolean? = when (e.actionMasked) {
    MotionEvent.ACTION_DOWN -> true
    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> false
    else -> null
}
