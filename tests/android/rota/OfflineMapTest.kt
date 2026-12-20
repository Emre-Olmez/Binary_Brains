package dev.binarybrains.rota

import android.graphics.BitmapFactory
import dev.binarybrains.R
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 37])
class OfflineMapTest {
    @Test fun eachPresetHasADecodableLocalMapWithoutPermission() {
        val app = RuntimeEnvironment.getApplication()
        val images = mapOf(
            "Çendik Plajı" to R.drawable.map_cendik,
            "Burdur Müzesi" to R.drawable.map_museum,
            "Salda Gölü Tabiat Parkı" to R.drawable.map_salda
        )
        assertEquals(images.keys, destinations.map { it.name }.toSet())
        for (target in destinations) {
            assertEquals(images.getValue(target.name), target.mapResource)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(app.resources, target.mapResource, bounds)
            assertEquals(1200, bounds.outWidth)
            assertEquals(680, bounds.outHeight)
        }
    }
}
