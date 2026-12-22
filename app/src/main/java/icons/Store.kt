package icons

import android.content.Context
import org.json.JSONObject

data class Draft(val label: String, val edit: Edit = Edit())

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("palette",0)
    var current: String?
        get() = prefs.getString("current",null)
        set(value) { prefs.edit().putString("current",value).apply() }
    var colors: Set<String>
        get() = prefs.getStringSet("colors",emptySet()).orEmpty().toSet()
        set(value) { prefs.edit().putStringSet("colors",value).apply() }
    fun save(key: String, draft: Draft) {
        val json = with(draft.edit) {
            JSONObject().put("label",draft.label).put("h",hue).put("s",saturation)
                .put("b",brightness).put("t",tint).put("hex",hex).put("bg",background)
        }
        prefs.edit().putString(key,json.toString()).apply()
    }
    fun read(key: String, name: String): Draft {
        val json = JSONObject(prefs.getString(key,null) ?: return Draft(name))
        return Draft(json.getString("label"), Edit(json.getInt("h"),json.getInt("s"),
            json.getInt("b"),json.getBoolean("t"),json.getString("hex"),json.optBoolean("bg")))
    }
}
