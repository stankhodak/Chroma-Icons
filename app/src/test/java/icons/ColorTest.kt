package icons

import org.junit.Assert.*
import org.junit.Test

class ColorTest {
    @Test fun edgesAndReset() {
        for (alpha in 0..255) {
            val pixel = (alpha shl 24) or 0xff0000
            assertEquals(pixel,Edit().pixel(pixel))
            for (edit in listOf(Edit(120), Edit(0,-50,20),Edit(tint=true))) {
                assertEquals(alpha,edit.pixel(pixel) ushr 24)
            }
        }
        assertEquals(0x00112233,Edit(tint=true).pixel(0x00112233))
    }
    @Test fun wheelAndClamping() {
        assertEquals(0x7800ff00,Edit(120).pixel(0x78ff0000))
        assertEquals(0x780000ff,Edit(-120).pixel(0x78ff0000))
        assertEquals(0x78ffffff,Edit(saturation=-100).pixel(0x78ff0000))
        assertEquals(0x78000000,Edit(brightness=-100).pixel(0x78553311))
        assertEquals(0x78123456,Edit(tint=true,hex="123456").pixel(0x78ffffff))
    }
    @Test fun shadedTintKeepsDetail() {
        val edit = Edit(tint=true,hex="3088CC")
        val (dark,pale,clear,faint) = edit.shaded(intArrayOf(-0x1000000,-1,0x00112233,0x40ffffff)).toList()
        assertEquals(0xff113047.toInt(),dark)
        assertEquals(0xffd6e7f5.toInt(),pale)
        assertEquals(0x00112233,clear)
        assertEquals(0x40d6e7f5,faint)
    }
    @Test fun shadedTintIsExactForOneTone() {
        val edit = Edit(tint=true,hex="3088CC")
        assertArrayEquals(intArrayOf(0xff3088cc.toInt(),0x803088cc.toInt()),
            edit.shaded(intArrayOf(-1,0x80ffffff.toInt())))
        val pixels = intArrayOf(-1,-0x1000000)
        assertArrayEquals(pixels,edit.copy(hex="308").shaded(pixels))
    }
    @Test fun greyDetection() {
        assertTrue(isGrey(intArrayOf(-1,-0x1000000,0xff808080.toInt(),0x00ff0000)))
        assertFalse(isGrey(intArrayOf(-1,0xffff0000.toInt())))
    }
    @Test fun logoDetection() {
        fun square(side: Int) = IntArray(108*108) {
            val edge = (108-side)/2
            if (it%108 in edge until edge+side && it/108 in edge until edge+side) -1 else 0
        }
        assertTrue(isLogo(square(30),108))
        assertFalse(isLogo(square(0),108))
        assertFalse(isLogo(square(108),108))
        assertFalse(isLogo(square(72),108))
    }
}
