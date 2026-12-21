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
}
