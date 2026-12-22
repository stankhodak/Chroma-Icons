package icons

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class IconTest {
    private val c = InstrumentationRegistry.getInstrumentation().targetContext
    private val blue = Edit(tint=true,hex="3088CC")
    private val tint = Color.parseColor("#3088CC")
    private fun source(name: String) = c.targets("fixture.chroma").single { it.name == name }.source(c,288)
    private val Bitmap.middle get() = getPixel(width/2,height/2)
    private val Bitmap.edge get() = getPixel(width/4,height/4)

    @Test fun layeredIconTintsOnePart() {
        val icon = source("Chroma Alpha")
        assertTrue(icon.layered)
        assertTrue(icon.art.adaptive)
        assertFalse(icon.grey)
        val logo = icon.applyEdit(blue).bitmap
        assertEquals(tint,logo.middle)
        assertEquals(Color.WHITE,logo.edge)
        val background = icon.applyEdit(blue.copy(background=true)).bitmap
        assertEquals(Color.RED,background.middle)
        assertEquals(tint,background.edge)
        val adjusted = icon.applyEdit(Edit(hue=120)).bitmap
        assertEquals(Color.GREEN,adjusted.middle)
        assertEquals(Color.WHITE,adjusted.edge)
    }

    @Test fun onePieceIconKeepsDetail() {
        val icon = source("Chroma Beta")
        assertFalse(icon.layered)
        assertFalse(icon.art.adaptive)
        assertTrue(icon.grey)
        val shaded = icon.applyEdit(blue).bitmap
        assertEquals(Color.parseColor("#113047"),shaded.middle)
        assertEquals(Color.parseColor("#D6E7F5"),shaded.edge)
    }

    @Test fun targetsStayEqualBetweenLoads() {
        assertEquals(c.targets("fixture.chroma"),c.targets("fixture.chroma"))
    }

    @Test fun draftsFromFirstVersionLoad() {
        val prefs = c.getSharedPreferences("palette",0)
        val key = "test/old"
        try {
            prefs.edit().putString(key,"""{"label":"Old","h":1,"s":2,"b":3,"t":true,"hex":"3088CC"}""").commit()
            assertEquals(Draft("Old",Edit(1,2,3,true,"3088CC")),Store(c).read(key,""))
            val next = Draft("New",blue.copy(background=true))
            Store(c).save(key,next)
            assertEquals(next,Store(c).read(key,""))
        } finally {
            prefs.edit().remove(key).commit()
        }
    }
}
