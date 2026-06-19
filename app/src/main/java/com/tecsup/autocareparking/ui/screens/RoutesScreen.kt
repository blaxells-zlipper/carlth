package com.tecsup.autocareparking.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.data.local.WeatherCacheEntity
import com.tecsup.autocareparking.viewmodel.RoutesViewModel
import com.tecsup.autocareparking.viewmodel.ServicePlace
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutesScreen(viewModel: RoutesViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Rutas", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text("Clima, servicios y mapa offline", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WeatherCard(
                    weather = uiState.lastWeather,
                    isLoading = uiState.isLoadingWeather,
                    error = uiState.weatherError,
                    onRefresh = viewModel::fetchWeather
                )
            }

            item {
                DestinationCard(
                    destination = uiState.destination,
                    onDestinationChange = viewModel::onDestinationChange,
                    onOpenRoute = {
                        val query = uiState.destination.ifBlank { "gasolinera cercana" }
                        context.startActivity(routeIntent(query))
                    }
                )
            }

            item {
                OfflineMapCard(uiState.parkingLocations, uiState.servicePlaces)
            }

            items(uiState.servicePlaces) { place ->
                ServicePlaceCard(
                    place = place,
                    onOpenRoute = {
                        context.startActivity(routeIntent("${place.latitude},${place.longitude}"))
                    }
                )
            }

            items(uiState.parkingLocations, key = { it.id }) { parking ->
                ParkingCard(
                    parking = parking,
                    onOpenRoute = {
                        context.startActivity(routeIntent("${parking.latitude},${parking.longitude}"))
                    }
                )
            }
        }
    }
}

@Composable
private fun WeatherCard(
    weather: WeatherCacheEntity?,
    isLoading: Boolean,
    error: String?,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp, 
                shape = RoundedCornerShape(16.dp),
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(8.dp))
                }
                Text("Clima Local", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            if (weather == null) {
                Text("Sin clima guardado. Actualiza cuando tengas internet.", color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${weather.temperature}°C en ${weather.placeName}", 
                        style = MaterialTheme.typography.headlineSmall, 
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Viento ${weather.windSpeed} km/h • Lluvia ${weather.precipitation} mm", 
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                Text("Actualizado: ${formatDate(weather.fetchedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f))
            }
            if (error != null) {
                Text("Error online: $error", color = MaterialTheme.colorScheme.errorContainer, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onRefresh, 
                enabled = !isLoading, 
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onPrimaryContainer, contentColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isLoading) "Actualizando..." else "Actualizar Clima Online")
            }
        }
    }
}

@Composable
private fun DestinationCard(
    destination: String,
    onDestinationChange: (String) -> Unit,
    onOpenRoute: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)), 
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Buscar Mejor Ruta", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = destination,
                onValueChange = onDestinationChange,
                label = { Text("Destino") },
                placeholder = { Text("Taller, grifo, lavado o dirección") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            )
            Button(
                onClick = onOpenRoute, 
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir Ruta en Mapas")
            }
        }
    }
}

@Composable
private fun OfflineMapCard(
    parkings: List<VehicleLogEntity>,
    places: List<ServicePlace>
) {
    val markerColor = MaterialTheme.colorScheme.primary
    val serviceColor = MaterialTheme.colorScheme.secondary
    val roadColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val mapBgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    
    Card(
        modifier = Modifier.fillMaxWidth().shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp)), 
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Mapa Offline", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text("Vista esquemática local. Las rutas reales se abren con conexión.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(mapBgColor, RoundedCornerShape(12.dp))
            ) {
                val w = size.width
                val h = size.height
                drawLine(roadColor, Offset(w * 0.12f, h * 0.3f), Offset(w * 0.88f, h * 0.3f), strokeWidth = 12f)
                drawLine(roadColor, Offset(w * 0.25f, h * 0.1f), Offset(w * 0.25f, h * 0.88f), strokeWidth = 12f)
                drawLine(roadColor, Offset(w * 0.12f, h * 0.72f), Offset(w * 0.88f, h * 0.72f), strokeWidth = 12f)
                val points = listOf(
                    Offset(w * 0.25f, h * 0.3f),
                    Offset(w * 0.62f, h * 0.72f),
                    Offset(w * 0.78f, h * 0.3f)
                )
                places.take(3).forEachIndexed { index, _ ->
                    drawCircle(serviceColor, radius = 16f, center = points[index])
                    drawCircle(Color.White, radius = 6f, center = points[index])
                }
                parkings.take(3).forEachIndexed { index, _ ->
                    drawCircle(markerColor, radius = 20f, center = Offset(w * (0.18f + index * 0.28f), h * 0.52f))
                    drawCircle(Color.White, radius = 8f, center = Offset(w * (0.18f + index * 0.28f), h * 0.52f))
                }
            }
        }
    }
}

@Composable
private fun ServicePlaceCard(
    place: ServicePlace,
    onOpenRoute: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp)), 
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("${place.category}: ${place.name}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            Text(place.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onOpenRoute, 
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ruta en carro")
            }
        }
    }
}

@Composable
private fun ParkingCard(
    parking: VehicleLogEntity,
    onOpenRoute: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp)), 
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Garage: ${parking.title}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            Text("${parking.locationName}: ${parking.latitude}, ${parking.longitude}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = onOpenRoute, 
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
            ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ruta en carro")
            }
        }
    }
}

private fun routeIntent(query: String): Intent {
    val uri = Uri.parse("google.navigation:q=${Uri.encode(query)}")
    return Intent(Intent.ACTION_VIEW, uri)
}

private fun formatDate(value: Long?): String {
    if (value == null) return "sin fecha"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date(value))
}
