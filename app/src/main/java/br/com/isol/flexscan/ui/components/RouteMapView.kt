package br.com.isol.flexscan.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import br.com.isol.flexscan.data.local.entity.SavedPlaceEntity
import br.com.isol.flexscan.data.location.RoutePoint
import br.com.isol.flexscan.ui.theme.AmberAlert
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.RedDanger
import br.com.isol.flexscan.ui.theme.TextPrimary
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
    darkTiles: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCentered by remember { mutableStateOf(false) }
    val isOnline = remember(context) { checkNetworkAvailable(context) }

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
                    fontSize = 13.sp
                )
            }
        }
        return
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AutoBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { mapView },
                    update = { view ->
                        if (darkTiles) {
                            val invertMatrix = ColorMatrix(
                                floatArrayOf(
                                    -1f, 0f, 0f, 0f, 255f,
                                    0f, -1f, 0f, 0f, 255f,
                                    0f, 0f, -1f, 0f, 255f,
                                    0f, 0f, 0f, 1f, 0f
                                )
                            )
                            view.overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(invertMatrix))
                        } else {
                            view.overlayManager.tilesOverlay.setColorFilter(null)
                        }

                        view.overlays.clear()

                        val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }
                        if (geoPoints.size >= 2) {
                            val polyline = Polyline().apply {
                                setPoints(geoPoints)
                                outlinePaint.color = Color.parseColor("#0284C7")
                                outlinePaint.strokeWidth = 10f
                            }
                            view.overlays.add(polyline)
                        }

                        geoPoints.firstOrNull()?.let { start ->
                            view.overlays.add(
                                Marker(view).apply {
                                    position = start
                                    title = "Início (Verde)"
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                }
                            )
                        }

                        if (geoPoints.size >= 2) {
                            view.overlays.add(
                                Marker(view).apply {
                                    position = geoPoints.last()
                                    title = "Fim (Vermelho)"
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                }
                            )
                        }

                        currentLocation?.let { cur ->
                            view.overlays.add(
                                Marker(view).apply {
                                    position = GeoPoint(cur.latitude, cur.longitude)
                                    title = "Posição Atual"
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                }
                            )
                        }

                        savedPlaces.forEach { place ->
                            view.overlays.add(
                                Marker(view).apply {
                                    position = GeoPoint(place.latitude, place.longitude)
                                    title = place.name
                                    snippet = place.addressText
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                }
                            )
                        }

                        if (!hasCentered) {
                            hasCentered = true
                            centerMapOnData(view, geoPoints, currentLocation, savedPlaces)
                        }

                        view.invalidate()
                    }
                )

                if (!isOnline) {
                    Surface(
                        color = AutoSurface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Sem conexão para carregar o mapa — a rota continua sendo gravada",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = {
                        val geoPoints = routePoints.map { GeoPoint(it.latitude, it.longitude) }
                        centerMapOnData(mapView, geoPoints, currentLocation, savedPlaces)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Centralizar mapa",
                        tint = CyanAccent
                    )
                }
            }
        }

        // Legenda curta de marcadores
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MapLegendDot(color = EmeraldPrimary, label = "Início")
            MapLegendDot(color = RedDanger, label = "Fim")
            MapLegendDot(color = CyanAccent, label = "Rota / Atual")
            if (savedPlaces.isNotEmpty()) {
                MapLegendDot(color = AmberAlert, label = "Locais")
            }
        }
    }
}

@Composable
private fun MapLegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
    }
}

private fun centerMapOnData(
    view: MapView,
    geoPoints: List<GeoPoint>,
    currentLocation: RoutePoint?,
    savedPlaces: List<SavedPlaceEntity>
) {
    when {
        geoPoints.size >= 2 -> {
            val box = BoundingBox.fromGeoPoints(geoPoints)
            view.post {
                runCatching { view.zoomToBoundingBox(box, true, 64) }
            }
        }
        currentLocation != null -> {
            view.controller.setCenter(GeoPoint(currentLocation.latitude, currentLocation.longitude))
        }
        savedPlaces.isNotEmpty() -> {
            val first = savedPlaces.first()
            view.controller.setCenter(GeoPoint(first.latitude, first.longitude))
        }
    }
}

private fun checkNetworkAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val net = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(net) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

fun openInExternalMaps(context: Context, latitude: Double, longitude: Double, label: String) {
    val encodedLabel = Uri.encode(label)
    val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
