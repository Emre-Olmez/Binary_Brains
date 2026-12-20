package dev.binarybrains.rota

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.CancellationSignal
import android.provider.Settings
import android.webkit.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.util.Locale

// Only these public demo destinations can be sent to the map provider.
internal data class Destination(val name: String, val lat: Double, val lon: Double) {
    val embed: String get() {
        val box = listOf(lon-0.012,lat-0.006,lon+0.012,lat+0.006)
            .joinToString(",") { String.format(Locale.US, "%.6f", it) }
        return "https://www.openstreetmap.org/export/embed.html?bbox=$box&layer=mapnik&marker=$lat,$lon"
    }
}

internal val destinations = listOf(
    Destination("Çendik Plajı", 37.692108, 30.185003),
    Destination("Burdur Müzesi", 37.719479, 30.286228),
    Destination("Salda Gölü Tabiat Parkı", 37.520758, 29.681522)
)
internal fun fixedTarget(route: Route?): Destination? = when(route?.location) {
    "Burdur Gölü sahili" -> destinations.first()
    else -> destinations.find { it.name == route?.location }
}
internal fun showMap(granted: Boolean, inForeground: Boolean) = granted && inForeground
private const val permission = Manifest.permission.ACCESS_COARSE_LOCATION
private fun Context.allowed() = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
internal class PermissionGate(val granted: Boolean, val foreground: Boolean, val request: ()->Unit)

@Composable internal fun rememberPermissionGate(): PermissionGate {
    val ctx = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var allowed by remember { mutableStateOf(ctx.allowed()) }
    var active by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed=it }
    DisposableEffect(lifecycle, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            when(event) {
                Lifecycle.Event.ON_RESUME -> { allowed=ctx.allowed(); active=true }
                Lifecycle.Event.ON_PAUSE -> active=false
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return PermissionGate(allowed,active) {
        if (!ctx.allowed()) launcher.launch(permission) else allowed=true
    }
}

// Only a rounded distance is shown. No location is written to a workout or WebView.
@SuppressLint("MissingPermission")
@Composable private fun Distance(target: Destination) {
    val ctx=LocalContext.current
    var distance by remember(target) { mutableStateOf<String?>(null) }
    val unavailable="Yaklaşık uzaklık alınamadı. Hedef haritada işaretli."
    DisposableEffect(ctx,target) {
        val manager=ctx.getSystemService(LocationManager::class.java)
        val signal=CancellationSignal()
        try {
            if(ctx.allowed() && manager!=null && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                LocationManagerCompat.getCurrentLocation(manager,LocationManager.NETWORK_PROVIDER,
                    signal,ContextCompat.getMainExecutor(ctx)) { point ->
                    if(!signal.isCanceled) {
                        distance=if(point==null) unavailable else {
                            val result=FloatArray(1)
                            Location.distanceBetween(point.latitude,point.longitude,target.lat,target.lon,result)
                            val d=result[0]/1000
                            if(d<1) "Hedef yaklaşık 1 km içinde"
                            else String.format(Locale.forLanguageTag("tr-TR"),"Kuş uçuşu yaklaşık %.0f km",d)
                        }
                    }
                }
            } else distance=unavailable
        } catch (_: SecurityException) { distance=unavailable }
          catch (_: IllegalArgumentException) { distance=unavailable }
        onDispose { signal.cancel() }
    }
    LaunchedEffect(target) { delay(12000); if(distance==null) distance=unavailable }
    Note(distance ?: "Hedefe yaklaşık uzaklık hesaplanıyor…")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable private fun MapPreview(target: Destination) {
    var error by remember(target) { mutableStateOf(false) }
    var loading by remember(target) { mutableStateOf(true) }
    var version by remember { mutableIntStateOf(0) }
    key(version,target) {
        LaunchedEffect(Unit) { delay(15000); if(loading) error=true }
        Box(full.height(195.dp).clip(Round).background(Mist), contentAlignment=Alignment.Center) {
            if(error) {
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Note("Harita yüklenemedi. Bağlantını kontrol et.")
                    TextButton({version++;loading=true;error=false}) { Text("Yeniden dene") }
                }
            } else {
                AndroidView(modifier=Modifier.fillMaxSize(), factory={context ->
                    WebView(context).apply {
                        contentDescription="Varış noktası haritası · "+target.name
                        settings.apply {
                            allowFileAccess=false
                            allowContentAccess=false
                            setGeolocationEnabled(false)
                            mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            javaScriptEnabled=true // Required by the fixed, HTTPS-only OSM embed.
                            userAgentString += " MoveFor/1.0 (dev.binarybrains.rota)"
                        }
                        webViewClient=object: WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                val uri=request.url
                                if(request.isForMainFrame && uri.scheme=="https" &&
                                    uri.host in setOf("www.openstreetmap.org","openstreetmap.org","osm.org")) {
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW,uri)) }
                                    catch (_: android.content.ActivityNotFoundException) { error=true }
                                }
                                return true
                            }
                            override fun onPageFinished(view: WebView, url: String) { loading=false }
                            override fun onReceivedError(view: WebView, request: WebResourceRequest, detail: WebResourceError) {
                                if(request.isForMainFrame || request.url.host=="tile.openstreetmap.org") error=true
                            }
                            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                                if(request.isForMainFrame || request.url.host=="tile.openstreetmap.org") error=true
                            }
                        }
                        loadUrl(target.embed)
                    }
                },onRelease={it.stopLoading();it.destroy()},update={})
                if(loading) CircularProgressIndicator(Modifier.size(28.dp))
            }
        }
    }
}

@Composable internal fun TargetPanel(gate: PermissionGate,target: Destination, paused: Boolean) {
    val ctx=LocalContext.current
    if(showMap(gate.granted,gate.foreground)) Panel {
        Row(full,verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Note("Varış noktası")
                Title(target.name)
            }
            TextButton({
                val uri=("geo:${target.lat},${target.lon}?q=${target.lat},${target.lon}("+Uri.encode(target.name)+")").toUri()
                try { ctx.startActivity(Intent(Intent.ACTION_VIEW,uri)) }
                catch (_: android.content.ActivityNotFoundException) {
                    try { ctx.startActivity(Intent(Intent.ACTION_VIEW,target.embed.toUri())) }
                    catch (_: android.content.ActivityNotFoundException) { /* Embedded preview remains available. */ }
                }
            }) { Text("Haritada aç ↗") }
        }
        MapPreview(target)
        if(!paused) Distance(target)
    } else if(gate.foreground) {
        Panel {
            Title(target.name)
            Note("Konum izni kapalı. Yaklaşık konumun yalnızca uzaklığı hesaplamak için kullanılır. Harita açılırsa OpenStreetMap seçilen hedefi alır.")
            Action("Haritayı göster",false) { gate.request() }
            TextButton({ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package",ctx.packageName,null)))}) { Text("İzin ayarlarını aç") }
        }
    }
}
