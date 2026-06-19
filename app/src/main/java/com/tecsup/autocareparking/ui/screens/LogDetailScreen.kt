package com.tecsup.autocareparking.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecsup.autocareparking.data.local.LOG_MAINTENANCE
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import com.tecsup.autocareparking.viewmodel.LogDetailViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogDetailScreen(
    viewModel: LogDetailViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val log = uiState.log

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle del Registro", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (log != null) {
                        IconButton(onClick = { onEdit(log.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            log == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("El registro ya no existe.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else -> DetailContent(
                log = log,
                onDelete = { viewModel.deleteLog(log, onBack) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun DetailContent(
    log: VehicleLogEntity,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 4.dp, 
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                ),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(log.type, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                
                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                InfoLine("Costo", "S/ ${money(log.cost)}", isHighlight = true)
                InfoLine("Fecha", log.date)
                InfoLine("Ubicación", log.locationName)
                InfoLine("Kilometraje", "${log.odometerKm} km")
                InfoLine("Descripción", log.description.ifBlank { "Sin descripción" })
                
                if (log.type == LOG_MAINTENANCE) {
                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    InfoLine("Intervalo", "Cada ${log.maintenanceEveryKm} km")
                    InfoLine("Próximo mantenimiento", "${log.nextMaintenanceKm} km", isHighlight = true)
                }
                if (log.latitude != null && log.longitude != null) {
                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    InfoLine("Coordenadas", "${log.latitude}, ${log.longitude}")
                }
            }
        }

        if (log.type == LOG_MAINTENANCE) {
            Button(
                onClick = { context.startActivity(calendarIntent(log)) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
            ) {
                Icon(Icons.Default.DateRange, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Agregar mantenimiento al calendario", fontWeight = FontWeight.Bold)
            }
        }

        if (log.latitude != null && log.longitude != null) {
            Button(
                onClick = { context.startActivity(routeIntent(log)) },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
            ) {
                Icon(Icons.Default.Map, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abrir ruta online", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = onDelete, 
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Eliminar Registro", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String, isHighlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value, 
            style = if (isHighlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, 
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
            color = if (isHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun calendarIntent(log: VehicleLogEntity): Intent {
    val start = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 7)
    }
    val end = Calendar.getInstance().apply {
        timeInMillis = start.timeInMillis
        add(Calendar.HOUR_OF_DAY, 1)
    }

    return Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "Mantenimiento: ${log.title}")
        putExtra(CalendarContract.Events.EVENT_LOCATION, log.locationName)
        putExtra(CalendarContract.Events.DESCRIPTION, "Recordatorio AutoCare. Proximo kilometraje: ${log.nextMaintenanceKm} km.")
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.timeInMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.timeInMillis)
    }
}

private fun routeIntent(log: VehicleLogEntity): Intent {
    val uri = Uri.parse("google.navigation:q=${log.latitude},${log.longitude}")
    return Intent(Intent.ACTION_VIEW, uri)
}
