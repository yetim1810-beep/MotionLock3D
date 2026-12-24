package com.motionlock
import android.app.WallpaperManager
import android.content.*
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect

private val Purple = Color(0xFF9B5CFF)
private val Blue = Color(0xFF2196FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContent {
            MaterialTheme(darkColorScheme(primary = Purple, secondary = Blue, background = Color.Black, surface = Color.Black)) {
                Surface(Modifier.fillMaxSize()) { Root() }
            }
        }
    }
}

@Composable
fun Root() {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Config?>(null) }
    var favs by remember { mutableStateOf(store.favorites) }
    var smooth by remember { mutableStateOf(store.smooth) }
    Crossfade(editing != null, Modifier.safeDrawingPadding(), label = "nav") { open ->
        if (open) editing?.let { start ->
            Editor(start, onBack = { editing = null }) { favs = favs + it.encode(); store.favorites = favs }
        } else Column {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(listOf("MotionLock 3D", "Favorites", "Settings", "About")[tab], fontSize = 28.sp)
                when (tab) {
                    0 -> SCENES.forEachIndexed { i, name -> Glass(name, i) { editing = Config(scene = i) } }
                    1 -> {
                        if (favs.isEmpty()) Text("Save a design in the editor and it appears here.")
                        favs.sorted().forEach { s ->
                            val c = Config.decode(s)
                            Glass("${SCENES[c.scene]} · speed ${"%.1f".format(c.speed)}", c.scene) { editing = c }
                            TextButton({ favs = favs - s; store.favorites = favs }) { Text("Remove") }
                        }
                    }
                    2 -> Row {
                        Text("60 fps (uses more battery)", Modifier.weight(1f))
                        Switch(smooth, { smooth = it; store.smooth = it })
                    }
                    else -> Text("MotionLock 3D 1.0\n\nAn animated live wallpaper. It does not replace or bypass your secure lock screen. " +
                        "Whether it can show on the lock screen depends on your phone maker and Android version. " +
                        "Lock screens usually do not pass touches to wallpapers.")
                }
            }
            NavigationBar(containerColor = Color.Black) {
                listOf("⌂" to "Home", "♥" to "Favorites", "⚙" to "Settings", "ⓘ" to "About").forEachIndexed { i, (icon, label) ->
                    NavigationBarItem(tab == i, { tab = i }, { Text(icon, fontSize = 20.sp) }, label = { Text(label) })
                }
            }
        }
    }
}

@Composable
fun Glass(title: String, scene: Int, onClick: () -> Unit) {
    val tint = listOf(Purple, Blue, Color(0xFFE040A0), Color(0xFF00A6C8), Color(0xFF5548E8))[scene]
    Card(onClick, Modifier.fillMaxWidth().height(100.dp), shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(.2f))) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(tint.copy(.7f), Color.Black))).padding(20.dp)) {
            Text(title, fontSize = 20.sp)
        }
    }
}

@Composable
fun Editor(start: Config, onBack: () -> Unit, onSave: (Config) -> Unit) {
    val context = LocalContext.current
    var c by remember { mutableStateOf(start) }
    val view = remember { SceneView(context) }
    BackHandler(onBack = onBack)
    LifecycleResumeEffect(view) { view.start(); onPauseOrDispose { view.stop() } }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        AndroidView({ view }, Modifier.fillMaxWidth().weight(1f), update = { it.config = c })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text("Effect: ${SCENES[c.scene]}")
            Slider(c.scene.toFloat(), { c = c.copy(scene = Math.round(it)) }, valueRange = 0f..4f, steps = 3)
            Text("Speed"); Slider(c.speed, { c = c.copy(speed = it) }, valueRange = 0.2f..2.5f)
            Text("Color"); Slider(c.hue, { c = c.copy(hue = it) })
            Text("Brightness"); Slider(c.bright, { c = c.copy(bright = it) }, valueRange = 0.3f..1.5f)
            Row {
                Text("Particles / extra effects", Modifier.weight(1f))
                Switch(c.particles, { c = c.copy(particles = it) })
            }
            Button({ apply(context, c) }, Modifier.fillMaxWidth()) { Text("Set as live wallpaper") }
            OutlinedButton({ onSave(c); Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show() },
                Modifier.fillMaxWidth()) { Text("Save to favorites") }
            TextButton(onBack) { Text("Back") }
        }
    }
}

private fun apply(context: Context, c: Config) {
    Store(context).active = c
    val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, MotionService::class.java))
    try { context.startActivity(direct) } catch (e: ActivityNotFoundException) {
        try { context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
        catch (e2: ActivityNotFoundException) {
            Toast.makeText(context, "This device has no live wallpaper picker", Toast.LENGTH_LONG).show()
        }
    }
}
