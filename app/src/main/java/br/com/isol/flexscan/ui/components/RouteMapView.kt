package br.com.isol.flexscan.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.isol.flexscan.data.local.entity.SavedPlaceEntity
import br.com.isol.flexscan.data.location.RoutePoint
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.TextSecondary
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun RouteMapView(
    routePoints: List<RoutePoint>,
    currentLocation: RoutePoint? = null,
    savedPlaces: List<SavedPlaceEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val mapView = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
        }
    }

    DisposableEffect(Unit) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    val hasAnyGeo = routePoints.isNotEmpty() || currentLocation != null || savedPlaces.isNotEmpty()

    if (!hasAnyGeo) {
        Surface(
            modifier = modifier,
            color = AutoSurfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AutoBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Aguardando sinal GPS para exibir o mapa...",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
        return
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AutoBorder)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView },
            update = { view ->
                view.overlays.clear()

                val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }
                if (geoPoints.size >= 2) {
                    val polyline = Polyline().apply {
                        setPoints(geoPoints)
                        outlinePaint.color = Color.parseColor("#00E5FF")
                        outlinePaint.strokeWidth = 10f
                    }
                    view.overlays.add(polyline)
                }

                geoPoints.firstOrNull()?.let { start ->
                    val startMarker = Marker(view).apply {
                        position = start
                        title = "Início"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(startMarker)
                }

                if (geoPoints.size >= 2) {
                    val endMarker = Marker(view).apply {
                        position = geoPoints.last()
                        title = "Fim"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(endMarker)
                }

                currentLocation?.let { cur ->
                    val curMarker = Marker(view).apply {
                        position = GeoPoint(cur.latitude, cur.longitude)
                        title = "Posição Atual"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(curMarker)
                }

                savedPlaces.forEach { place ->
                    val placeMarker = Marker(view).apply {
                        position = GeoPoint(place.latitude, place.longitude)
                        title = place.name
                        snippet = place.addressText
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(placeMarker)
                }

                when {
                    geoPoints.size >= 2 -> {
                        val box = BoundingBox.fromGeoPoints(geoPoints)
                        view.post {
                            runCatching { view.zoomToBoundingBox(box, true, 64) }
                        }
                    }
                    currentLocation != null -> {
                        view.controller.setCenter(
                            GeoPoint(currentLocation.latitude, currentLocation.longitude)
                        )
                    }
                    savedPlaces.isNotEmpty() -> {
                        val first = savedPlaces.first()
                        view.controller.setCenter(GeoPoint(first.latitude, first.longitude))
                    }
                }

                view.invalidate()
            }
        )
    }
}

fun openInExternalMaps(context: Context, latitude: Double, longitude: Double, label: String) {
    val encodedLabel = Uri.encode(label)
    val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

