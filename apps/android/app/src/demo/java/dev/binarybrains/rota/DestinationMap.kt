package dev.binarybrains.rota

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.CancellationSignal
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.binarybrains.R
import kotlinx.coroutines.delay
import java.util.Locale

internal data class Destination(
    val name: String, val lat: Double, val lon: Double, @DrawableRes val mapResource: Int
) {
    val url get() = "https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=15/$lat/$lon"
}

internal val destinations = listOf(
    Destination("Çendik Plajı", 37.692108, 30.185003, R.drawable.map_cendik),
    Destination("Burdur Müzesi", 37.719479, 30.286228, R.drawable.map_museum),
    Destination("Salda Gölü Tabiat Parkı", 37.520758, 29.681522, R.drawable.map_salda)
)

internal fun fixedTarget(route: Route?): Destination? = when(route?.location) {
    "Burdur Gölü sahili" -> destinations.first()
    else -> destinations.find { it.name == route?.location }
}
internal fun showDistance(granted: Boolean, inForeground: Boolean, paused: Boolean) = granted && inForeground && !paused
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

// Only a rounded distance is shown. No location is written to a workout or map.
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

private fun Context.openLink(uri: Uri, fallback: String? = null) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        if (fallback != null) openLink(fallback.toUri())
        else Toast.makeText(this, "Bağlantıyı açacak uygulama bulunamadı.", Toast.LENGTH_SHORT).show()
    }
}

@Composable internal fun MapPreview(target: Destination) {
    val ctx = LocalContext.current
    Image(
        painterResource(target.mapResource),
        "Varış noktası haritası · ${target.name}",
        full.aspectRatio(1200f / 680f).clip(Round)
    )
    Row(full, verticalAlignment = Alignment.CenterVertically) {
        TextButton(
            onClick = { ctx.openLink("https://www.openstreetmap.org/copyright".toUri()) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(0.dp)
        ) { Text("© OpenStreetMap katkıcıları", style = MaterialTheme.typography.labelSmall, color = Grey) }
        TextButton({
            val point = "${target.lat},${target.lon}"
            ctx.openLink("geo:$point?q=$point(${Uri.encode(target.name)})".toUri(), target.url)
        }) { Text("Haritada aç ↗") }
    }
}

@Composable internal fun TargetPanel(gate: PermissionGate, target: Destination, paused: Boolean) {
    val ctx = LocalContext.current
    Panel {
        Note("Varış noktası")
        Title(target.name)
        MapPreview(target)
        if (showDistance(gate.granted, gate.foreground, paused)) Distance(target)
        else if (!gate.granted && gate.foreground && !paused) {
            Note("Hedefe uzaklığını görmek için yaklaşık konum izni verebilirsin.")
            Action("Uzaklığı hesapla", false) { gate.request() }
            TextButton({
                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", ctx.packageName, null)))
            }) { Text("İzin ayarlarını aç") }
        }
    }
}
