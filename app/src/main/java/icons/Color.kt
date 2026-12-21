package icons

import kotlin.math.*

data class Edit(val hue: Int = 0, val saturation: Int = 0, val brightness: Int = 0,
                val tint: Boolean = false, val hex: String = "8866FF") {
    fun pixel(argb: Int): Int {
        val alpha = argb and -0x1000000
        if (alpha == 0) return argb
        if (tint) return if (hex.length == 6) alpha or (hex.toIntOrNull(16) ?: return argb) else argb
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
}
