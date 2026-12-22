package icons

import kotlin.math.*

data class Edit(val hue: Int = 0, val saturation: Int = 0, val brightness: Int = 0,
                val tint: Boolean = false, val hex: String = "8866FF", val background: Boolean = false) {
    private val color get() = if (hex.length == 6) hex.toIntOrNull(16) else null

    fun pixel(argb: Int): Int {
        val alpha = argb and -0x1000000
        if (alpha == 0) return argb
        if (tint) return alpha or (color ?: return argb)
        if (hue == 0 && saturation == 0 && brightness == 0) return argb
        val r = argb shr 16 and 255
        val g = argb shr 8 and 255
        val b = argb and 255
        val top = maxOf(r,g,b)
        val delta = (top - minOf(r,g,b)).toFloat()
        val sector = when {
            delta == 0f -> 0f
            top == r -> (g-b)/delta
            top == g -> 2+(b-r)/delta
            else -> 4+(r-g)/delta
        }
        val h = (sector + hue/60f + 12f) % 6f
        val s = (delta / max(1,top) * (1+saturation/100f)).coerceIn(0f,1f)
        val v = (top + brightness*2.55f).coerceIn(0f,255f)
        fun channel(n: Int): Int {
            val k = (n+h)%6f
            return (v*(1-s*min(k,4-k).coerceIn(0f,1f))).roundToInt()
        }
        return alpha or (channel(5) shl 16) or (channel(3) shl 8) or channel(1)
    }

    /** Flat colour, or the pixels unchanged while the hex code is incomplete. */
    fun flat(pixels: IntArray) = IntArray(pixels.size) { pixel(pixels[it]) }

    /** Dark to pale shades of the tint, stretched over the light and dark range of the pixels. */
    fun shaded(pixels: IntArray): IntArray {
        val target = color ?: return pixels
        val solid = pixels.filter { it ushr 24 >= SOLID }.ifEmpty { return flat(pixels) }
        val low = solid.minOf(::luma)
        val span = solid.maxOf(::luma) - low
        if (span < 24) return flat(pixels)
        return IntArray(pixels.size) { i ->
            val p = pixels[i]
            if (p ushr 24 == 0) return@IntArray p
            val t = ((luma(p)-low).toFloat()/span).coerceIn(0f,1f)
            fun channel(shift: Int): Int {
                val c = target shr shift and 255
                val dark = c*.35f
                val pale = c+(255-c)*.8f
                return (dark+(pale-dark)*t).roundToInt() shl shift
            }
            (p and -0x1000000) or channel(16) or channel(8) or channel(0)
        }
    }
}

private const val SOLID = 128

private fun luma(p: Int) = ((p shr 16 and 255)*299 + (p shr 8 and 255)*587 + (p and 255)*114)/1000

/** True when so few visible pixels carry colour that shifting hue would barely show. */
fun isGrey(pixels: IntArray): Boolean {
    var visible = 0
    var colored = 0
    for (p in pixels) if (p ushr 24 >= SOLID) {
        visible++
        val r = p shr 16 and 255
        val g = p shr 8 and 255
        val b = p and 255
        if (maxOf(r,g,b)-minOf(r,g,b) > 24) colored++
    }
    return colored*50 <= visible
}

/** Whether a square logo layer, seen through the central two thirds, is neither empty nor a full tile. */
fun isLogo(pixels: IntArray, size: Int): Boolean {
    val visible = size/6 until size-size/6
    val solid = visible.sumOf { y -> visible.count { x -> pixels[y*size+x] ushr 24 >= SOLID } }
    val area = visible.count()*visible.count()
    return solid*100 > area && solid*100 < area*90
}
