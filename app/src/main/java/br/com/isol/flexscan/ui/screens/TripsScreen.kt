package br.com.isol.flexscan.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.isol.flexscan.data.local.entity.TripEntity
import br.com.isol.flexscan.data.location.RoutePoint
import br.com.isol.flexscan.ui.components.RouteMapView
import br.com.isol.flexscan.ui.components.openInExternalMaps
import br.com.isol.flexscan.ui.theme.AutoBackground
import br.com.isol.flexscan.ui.theme.AutoBorder
import br.com.isol.flexscan.ui.theme.AutoSurface
import br.com.isol.flexscan.ui.theme.AutoSurfaceElevated
import br.com.isol.flexscan.ui.theme.CyanAccent
import br.com.isol.flexscan.ui.theme.EmeraldPrimary
import br.com.isol.flexscan.ui.theme.TextMuted
import br.com.isol.flexscan.ui.theme.TextPrimary
import br.com.isol.flexscan.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TripsScreen(trips: List<TripEntity>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AutoBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Histórico de Viagens",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                color = AutoSurface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, AutoBorder)
            ) {
                Text(
                    text = "${trips.size} trajetos",
                    color = CyanAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (trips.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = AutoSurface),
                border = BorderStroke(1.dp, AutoBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Nenhuma viagem gravada ainda. Ative o Modo Simulador ou conecte ao adaptador ELM327.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(trips, key = { it.id }) { trip ->
                    TripCard(trip = trip)
                }
            }
        }
    }
}

@Composable
private fun TripCard(trip: TripEntity) {
    var expanded by remember { mutableStateOf(false) }
    val dateStr = remember(trip.timestampMs) {
        SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault()).format(Date(trip.timestampMs))
    }
    val durationMin = (trip.durationSeconds / 60).coerceAtLeast(1)

    Card(
        colors = CardDefaults.cardColors(containerColor = AutoSurface),
        border = BorderStroke(1.dp, AutoBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trip.title,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "$dateStr • ${trip.routeType}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TripMetricMini(
                    label = "Distância",
                    value = String.format(Locale.getDefault(), "%.1f km", trip.distanceKm)
                )
                TripMetricMini(
                    label = "Duração",
                    value = "${durationMin} min"
                )
                TripMetricMini(
                    label = "Média",
                    value = String.format(Locale.getDefault(), "%.1f km/L", trip.avgConsumptionKmL),
                    valueColor = EmeraldPrimary
                )
                TripMetricMini(
                    label = "Custo",
                    value = String.format(Locale.getDefault(), "R$ %.2f", trip.totalCostBrl),
                    valueColor = CyanAccent
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = AutoBorder)
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = AutoSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DetailRow(
                                "Velocidade Média / Máxima",
                                String.format(
                                    Locale.getDefault(),
                                    "%.1f km/h • %d km/h",
                                    trip.avgSpeedKmh,
                                    trip.maxSpeedKmh
                                )
                            )
                            DetailRow(
                                "Combustível Consumido",
                                String.format(
                                    Locale.getDefault(),
                                    "%.2f L (%s)",
                                    trip.litersConsumed,
                                    trip.fuelTypeLabel
                                )
                            )
                            DetailRow("RPM Máximo", "${trip.maxRpm} RPM")
                            DetailRow("Eco Score", "${trip.ecoScore}/100")
                        }
                    }

                    val routePoints = remember(trip.routePointsJson) {
                        RoutePoint.listFromJson(trip.routePointsJson)
                    }
                    if (routePoints.isNotEmpty()) {
                        val context = LocalContext.current
                        Spacer(modifier = Modifier.height(10.dp))
                        RouteMapView(
                            routePoints = routePoints,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                        )
                        val destPt = routePoints.last()
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                openInExternalMaps(
                                    context = context,
                                    latitude = destPt.latitude,
                                    longitude = destPt.longitude,
                                    label = trip.title
                                )
                            },
                            border = BorderStroke(1.dp, CyanAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abrir destino no Maps", color = CyanAccent, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripMetricMini(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = TextPrimary
) {
    Column {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = valueColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(
            text = value,
            color = TextPrimary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }
}

