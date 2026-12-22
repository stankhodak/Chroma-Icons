package icons

import android.app.*
import android.content.*
import android.content.pm.*
import android.graphics.*
import android.graphics.drawable.*
import android.os.Bundle
import android.widget.Toast
import java.util.UUID

/** Equal while the app's code path is unchanged, so icons reload only after an install or update. */
data class Target(val id: ComponentName, val name: String, val path: String?) {
    lateinit var info: ActivityInfo
}

fun Context.targets(pkg: String? = null): List<Target> {
    val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
    return packageManager.queryIntentActivities(query, 0).mapNotNull {
        val a = it.activityInfo
        if (!a.exported || !a.enabled || !a.applicationInfo.enabled || a.packageName == packageName ||
            (a.permission != null && checkSelfPermission(a.permission) != PackageManager.PERMISSION_GRANTED)) null
        else Target(ComponentName(a.packageName, a.name), it.loadLabel(packageManager).toString(),
            a.applicationInfo.sourceDir).apply { info = a }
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

private fun Bitmap.pixels() = IntArray(width*height).also { getPixels(it,0,width,0,0,width,height) }

private fun IntArray.bitmap(n: Int) = Bitmap.createBitmap(this,n,n,Bitmap.Config.ARGB_8888)

/** An icon ready to preview or pin. Adaptive bitmaps keep their full bleed. */
data class Art(val bitmap: Bitmap, val adaptive: Boolean) {
    fun preview(context: Context): Bitmap {
        if (!adaptive) return bitmap
        val layer = BitmapDrawable(context.resources, bitmap)
        return AdaptiveIconDrawable(null, layer).render(bitmap.width*2/3)
    }
}

/** An app's own icon. [layers] holds background then logo, only when they can be tinted apart. */
class Source(val art: Art, private val layers: Pair<Bitmap,Bitmap>?) {
    val layered get() = layers != null
    private val whole by lazy { art.bitmap.pixels() }
    val grey by lazy { isGrey(whole) }

    fun applyEdit(edit: Edit): Art {
        val n = art.bitmap.width
        if (!edit.tint) return art.copy(bitmap=edit.flat(whole).bitmap(n))
        val (back,logo) = layers ?: return art.copy(bitmap=edit.shaded(whole).bitmap(n))
        fun Bitmap.tinted() = edit.flat(pixels()).bitmap(n)
        return art.copy(bitmap=if (edit.background) stack(back.tinted(),logo) else stack(back,logo.tinted()))
    }
}

private fun stack(back: Bitmap, logo: Bitmap) = Bitmap.createBitmap(back.width,back.height,Bitmap.Config.ARGB_8888).also {
    val canvas = Canvas(it)
    canvas.drawBitmap(back,0f,0f,null)
    canvas.drawBitmap(logo,0f,0f,null)
}

fun Target.source(c: Context, size: Int): Source {
    val icon = runCatching { info.loadIcon(c.packageManager) }.getOrNull()
        ?: c.packageManager.defaultActivityIcon
    if (icon !is AdaptiveIconDrawable) return Source(Art(icon.render(size),false),null)
    // Keep both layers' full bleed. Only the preview and launcher apply a mask.
    val n = size*3/2
    fun layer(drawable: Drawable?) = Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888).also {
        drawable?.setBounds(0,0,n,n)
        drawable?.draw(Canvas(it))
    }
    val back = layer(icon.background)
    val logo = layer(icon.foreground)
    return Source(Art(stack(back,logo),true),(back to logo).takeIf { isLogo(logo.pixels(),n) })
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
