package icons

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlin.math.roundToInt

class Main : ComponentActivity() {
    private var revision by mutableIntStateOf(0)
    override fun onResume() { super.onResume(); revision++ }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xffcbbaff))
                else lightColorScheme(primary = Color(0xff5535ad))
            MaterialTheme(colorScheme = scheme) {
                val store = remember { Store(this) }
                var key by remember { mutableStateOf(store.current) }
                var apps by remember { mutableStateOf<List<Target>?>(null) }
                var query by rememberSaveable { mutableStateOf("") }
                LaunchedEffect(revision) { apps = withContext(Dispatchers.IO) { targets() } }
                val selected = apps?.find { it.id.flattenToString() == key }
                fun select(value: String?) { store.current = value; key = value }
                BackHandler(key != null) { select(null) }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().imePadding().widthIn(max=640.dp)
                        .padding(horizontal=20.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                        when {
                            apps == null -> CircularProgressIndicator()
                            key == null -> Catalog(apps.orEmpty(),query,{query=it}) { select(it.id.flattenToString()) }
                            else -> {
                                TextButton({select(null)},Modifier.align(Alignment.Start)) { Text("‹  All apps") }
                                if (selected == null) Text(MISSING) else Editor(selected,store)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Catalog(apps: List<Target>, query: String, search: (String)->Unit, pick: (Target)->Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    Text("Chroma Icons",Modifier.fillMaxWidth().padding(vertical=20.dp),style=MaterialTheme.typography.headlineLarge)
    OutlinedTextField(query,search,Modifier.fillMaxWidth(),singleLine=true,label={Text("Search apps")},
        keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
        keyboardActions=KeyboardActions(onSearch={focus.clearFocus()}))
    val results = apps.filter { it.name.contains(query.trim(),true) }
    val repeated = remember(apps) { apps.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys }
    if (results.isEmpty()) Text("No matching apps",Modifier.padding(24.dp))
    LazyColumn(Modifier.padding(top=10.dp)) {
        items(results,key={it.id.flattenToString()}) { target ->
            val image by produceState<ImageBitmap?>(null,target) {
                value = withContext(Dispatchers.Default) { target.source(context,112).art.preview(context).asImageBitmap() }
            }
            ListItem(headlineContent={Text(target.name)}, supportingContent={
                Text(target.id.shortClassName.takeIf { target.name in repeated }
                    ?: target.id.packageName,maxLines=1)
            },leadingContent={ Box(Modifier.size(48.dp)) { image?.let { Image(it,null,Modifier.fillMaxSize()) } } },
                modifier=Modifier.clickable { pick(target) })
        }
    }
}

@Composable
fun Editor(target: Target, store: Store) {
    val context = LocalContext.current
    val source by produceState<Source?>(null,target) {
        value = withContext(Dispatchers.Default) { target.source(context,288).also { it.grey } }
    }
    source?.let { Editor(target,store,it) } ?: CircularProgressIndicator()
}

@Composable
private fun Editor(target: Target, store: Store, source: Source) {
    val context = LocalContext.current
    val key = target.id.flattenToString()
    var draft by remember(key) { mutableStateOf(store.read(key,target.name)) }
    val e = draft.edit
    var colors by remember { mutableStateOf(store.colors) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun update(next: Draft) { draft=next; store.save(key,next); message="" }
    fun change(edit: Edit) = update(draft.copy(edit=edit))
    val original = remember(source) { source.art.preview(context).asImageBitmap() }
    val output by produceState<Pair<Edit,Art>?>(null,source,e) {
        value = withContext(Dispatchers.Default) { e to source.applyEdit(e) }
    }
    val preview = remember(output) { output?.second?.preview(context)?.asImageBitmap() ?: original }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=24.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(target.name,style=MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(vertical=18.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
                for ((title,image) in listOf("Original" to original,"Preview" to preview)) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Image(image,title,Modifier.size(96.dp))
                        Text(title,Modifier.padding(top=8.dp))
                    }
                }
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            FilterChip(!e.tint,{change(e.copy(tint=false))},{Text("Adjust")})
            Spacer(Modifier.width(10.dp))
            FilterChip(e.tint,{change(e.copy(tint=true))},{Text("Tint")})
            Spacer(Modifier.weight(1f))
            TextButton({change(Edit())}) { Text("Reset") }
        }
        if (e.tint && source.layered) Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            FilterChip(!e.background,{change(e.copy(background=false))},{Text("Logo")})
            FilterChip(e.background,{change(e.copy(background=true))},{Text("Background")})
        }
        if (!e.tint) {
            if (source.grey) Text("This icon has little colour, so Hue may not change it. Try Tint.",
                style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Control("Hue",e.hue,-180..180,"°") { change(e.copy(hue=it)) }
            Control("Saturation",e.saturation,-100..100,"%") { change(e.copy(saturation=it)) }
            Control("Brightness",e.brightness,-100..100,"%") { change(e.copy(brightness=it)) }
        } else {
            Palette(e.hex,colors,{ change(e.copy(hex=it)) }) { colors=it; store.colors=it }
        }
        OutlinedTextField(draft.label,{update(draft.copy(label=it.take(64)))},Modifier.fillMaxWidth(),
            label={Text("Shortcut label")},singleLine=true)
        Button(onClick={
            val art = output?.takeIf { it.first == e }?.second ?: return@Button
            busy=true
            scope.launch {
                message=withContext(Dispatchers.IO) {
                    runCatching { context.pin(target.id,draft.label,art) }
                        .getOrDefault("Couldn’t request a shortcut. Unlock your phone and try again.")
                }
                busy=false
            }
        },enabled= !busy && output?.first == e && draft.label.isNotBlank() && (!e.tint || e.hex.length==6),
            modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) { Text("Add to home screen") }
        if (message.isNotEmpty()) Text(message,Modifier.semantics { liveRegion=LiveRegionMode.Polite })
        Text("Adds a separate shortcut. Your app drawer stays unchanged. Your launcher controls placement, shape and badges. Notification dots or counts may differ or be missing. Keep Chroma Icons installed.",
            style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Control(name:String, value:Int, range:IntRange, unit:String="", set:(Int)->Unit) {
    Column {
        Row { Text(name,Modifier.weight(1f)); Text("$value$unit") }
        Slider(value.toFloat(),{set(it.roundToInt())},Modifier.semantics { contentDescription=name },
            valueRange=range.first.toFloat()..range.last.toFloat())
    }
}

@Composable
fun Palette(hex:String, saved:Set<String>, choose:(String)->Unit, save:(Set<String>)->Unit) {
    val defaults=listOf("7353DB","007E85","F05262","FFB545","222222","FFFFFF")
    LazyRow {
        items((defaults+saved).distinct()) { color ->
            Box(Modifier.size(52.dp).clickable { choose(color) }.semantics { contentDescription="Use #$color" }
                .padding(6.dp).border(if(color==hex) 3.dp else 1.dp,MaterialTheme.colorScheme.outline,CircleShape)
                .padding(4.dp).background(Color(0xff000000L+color.toLong(16)),CircleShape))
        }
    }
    OutlinedTextField(hex,{ raw ->
        val text=raw.removePrefix("#").uppercase()
        if (text.length<=6 && text.all { it in "0123456789ABCDEF" }) choose(text)
    },Modifier.fillMaxWidth(),label={Text("Hex colour")},prefix={Text("#")},singleLine=true,isError=hex.length!=6)
    val rgb=hex.padEnd(6,'0').toInt(16)
    listOf("Red","Green","Blue").forEachIndexed { index,name ->
        val shift=16-index*8
        Control(name,(rgb shr shift) and 255,0..255) {
            choose(((rgb and (255 shl shift).inv()) or (it shl shift)).toString(16).padStart(6,'0').uppercase())
        }
    }
    TextButton({save(if(hex in saved) saved-hex else saved+hex)},enabled=hex.length==6 && hex !in defaults) {
        Text(if(hex in saved) "Delete preset" else "Save preset")
    }
}
