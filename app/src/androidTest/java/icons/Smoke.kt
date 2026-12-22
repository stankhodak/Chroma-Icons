package icons

import android.content.*
import android.content.pm.ShortcutManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.*
import org.junit.*
import org.junit.Assert.*

class Smoke {
    @get:Rule val ui = createAndroidComposeRule<Main>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val id = ComponentName("fixture.chroma","fixture.chroma.Beta")

    @Test fun editAndLaunch() {
        val c = instrumentation.targetContext
        assertEquals(2,c.targets(id.packageName).size)
        assertFalse(c.available(ComponentName("fixture.chroma","missing")))
        try {
            device.executeShellCommand("pm disable-user --user 0 fixture.chroma")
            assertFalse(c.available(id))
        } finally {
            device.executeShellCommand("pm enable --user 0 fixture.chroma")
        }
        assertTrue(c.available(id))
        ui.activityRule.scenario.recreate()
        fun tap(text:String) = ui.onNodeWithText(text).performScrollTo().performClick()
        fun await(text:String) = ui.waitUntil(10000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Search apps").performTextInput("Beta")
        ui.waitUntil(10000) { ui.onAllNodesWithText("Chroma Beta").fetchSemanticsNodes().size == 1 }
        ui.onNodeWithText("Chroma Beta").performClick()
        await("Tint")
        ui.onNodeWithText("This icon has little colour",substring=true).assertExists()
        tap("Tint")
        ui.onNodeWithText("Background").assertDoesNotExist()
        ui.onNodeWithText("Hex colour").performScrollTo().performTextReplacement("3088CC")
        tap("Save preset")
        ui.onNodeWithText("Shortcut label").performScrollTo().performTextReplacement("Ocean")
        ui.activityRule.scenario.recreate()
        await("Ocean")
        ui.onNodeWithText("Delete preset").assertExists()
        assertTrue("3088CC" in Store(c).colors)
        tap("Reset")
        assertEquals(Edit(),Store(c).read(id.flattenToString(),"").edit)
        tap("Tint")
        ui.onNodeWithContentDescription("Use #3088CC").performScrollTo().performClick()
        assertEquals("3088CC",Store(c).read(id.flattenToString(),"").edit.hex)
        val manager = requireNotNull(c.getSystemService(ShortcutManager::class.java))
        Assume.assumeTrue("Launcher lacks pinning",manager.isRequestPinShortcutSupported)
        tap("Add to home screen")
        val accept = By.pkg("com.android.launcher3").text(java.util.regex.Pattern.compile("(?i)add( automatically| to home screen)?"))
        requireNotNull(device.wait(Until.findObject(accept),10000)).click()
        ui.waitUntil(15000) { manager.pinnedShortcuts.any { it.shortLabel.toString() == "Ocean" } }
        device.waitForIdle()
        device.pressHome()
        val label = By.text("Ocean")
        var icon = device.wait(Until.findObject(label),3000)
        // Launcher3 reserves its first page and places new pins on a later page.
        for (page in 1..3) {
            if (icon != null) break
            val y = device.displayHeight / 2
            device.swipe(device.displayWidth*4/5,y,device.displayWidth/5,y,24)
            device.waitForIdle()
            icon = device.wait(Until.findObject(label),2500)
        }
        requireNotNull(icon) { "Pinned shortcut missing from home pages" }.click()
        assertTrue(device.wait(Until.hasObject(By.text(id.className)),10000))
    }

}
