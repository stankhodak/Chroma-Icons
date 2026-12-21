package icons

import android.app.*
import android.content.*
import android.content.pm.*
import android.graphics.*
import android.graphics.drawable.*
import android.os.Bundle
import android.widget.Toast
import java.util.UUID

data class Target(val id: ComponentName, val name: String, val info: ActivityInfo)

fun Context.targets(pkg: String? = null): List<Target> {
    val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
    return packageManager.queryIntentActivities(query, 0).mapNotNull {
        val a = it.activityInfo
        if (!a.exported || !a.enabled || !a.applicationInfo.enabled || a.packageName == packageName ||
            (a.permission != null && checkSelfPermission(a.permission) != PackageManager.PERMISSION_GRANTED)) null
        else Target(ComponentName(a.packageName, a.name), it.loadLabel(packageManager).toString(), a)
    }.distinctBy { it.id }.sortedBy { it.name.lowercase() }
}

fun Context.available(id: ComponentName) = targets(id.packageName).any { it.id == id }

private fun Drawable.render(size: Int) = Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888).also {
    val ratio = intrinsicWidth.coerceAtLeast(1).toFloat()/intrinsicHeight.coerceAtLeast(1)
    val x = ((size-size*ratio)/2).toInt().coerceAtLeast(0)
    val y = ((size-size/ratio)/2).toInt().coerceAtLeast(0)
    setBounds(x,y,size-x,size-y)
    draw(Canvas(it))
}

data class Art(val bitmap: Bitmap, val adaptive: Boolean) {
    fun preview(context: Context): Bitmap {
        if (!adaptive) return bitmap
        val layer = BitmapDrawable(context.resources, bitmap)
        return AdaptiveIconDrawable(null, layer).render(bitmap.width*2/3)
    }
    fun applyEdit(edit: Edit): Art {
        val n = bitmap.width
        val pixels = IntArray(n*n)
        bitmap.getPixels(pixels,0,n,0,0,n,n)
        for (i in pixels.indices) pixels[i] = edit.pixel(pixels[i])
        return Art(Bitmap.createBitmap(pixels,n,n,Bitmap.Config.ARGB_8888),adaptive)
    }
}

fun Target.art(c: Context, size: Int): Art {
    val icon = runCatching { info.loadIcon(c.packageManager) }.getOrNull()
        ?: c.packageManager.defaultActivityIcon
    if (icon !is AdaptiveIconDrawable) return Art(icon.render(size),false)
    // Keep both layers' full bleed. Only the preview and launcher apply a mask.
    val n = size*3/2
    val bitmap = Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    listOfNotNull(icon.background, icon.foreground).forEach {
        it.setBounds(0,0,n,n)
        it.draw(canvas)
    }
    return Art(bitmap,true)
}

const val MISSING = "App unavailable. Check that it’s installed and enabled."
fun Context.pin(id: ComponentName, label: String, art: Art): String {
    if (!available(id)) return MISSING
    val manager = getSystemService(ShortcutManager::class.java)
    if (manager == null || !manager.isRequestPinShortcutSupported)
        return "This launcher or profile doesn’t support pinning."
    val key = UUID.randomUUID().toString()
    val icon = if (art.adaptive) Icon.createWithAdaptiveBitmap(art.bitmap) else Icon.createWithBitmap(art.bitmap)
    val shortcut = ShortcutInfo.Builder(this,key).setShortLabel(label.trim()).setIcon(icon)
        .setIntent(Intent(this,Open::class.java).setAction(Intent.ACTION_MAIN)
            .putExtra("target",id.flattenToString())).build()
    val receipt = PendingIntent.getBroadcast(this,0,Intent(this,Pinned::class.java).setAction(key),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
    if (manager.requestPinShortcut(shortcut,receipt.intentSender))
        return "Check your launcher to confirm. Cancelling leaves the home screen unchanged."
    receipt.cancel()
    return "Launcher declined the request."
}

class Pinned : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Toast.makeText(context,"Launcher confirmed shortcut",Toast.LENGTH_SHORT).show()
    }
}

class Open : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        runCatching {
            val id = ComponentName.unflattenFromString(requireNotNull(intent.getStringExtra("target")))
            require(id != null && available(id))
            startActivity(Intent.makeMainActivity(id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
        }.onFailure { Toast.makeText(this,MISSING,Toast.LENGTH_LONG).show() }
        finish()
    }
}
