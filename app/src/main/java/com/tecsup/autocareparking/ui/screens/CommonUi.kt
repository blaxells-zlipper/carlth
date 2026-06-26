package com.tecsup.autocareparking.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tecsup.autocareparking.data.local.VehicleLogEntity
import java.util.Locale

@Composable
fun VehicleLogCard(
    log: VehicleLogEntity,
    onOpen: () -> Unit
) {
    val accent = logAccentColor(log.type)

    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accent.copy(alpha = 0.9f), RoundedCornerShape(99.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(50.dp)
                ) {
                    Icon(
                        imageVector = logIcon(log.type),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${log.locationName} • ${log.date}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "S/ ${money(log.cost)}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${log.odometerKm} km",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusPill(text = log.type.uppercase(), accent = accent)
                StatusPill(text = if (log.description.isBlank()) "Sin nota" else "Con nota", accent = MaterialTheme.colorScheme.primary)
                if (log.latitude != null && log.longitude != null) {
                    StatusPill(text = "Con mapa", accent = Color(0xFF4FA3FF))
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, accent: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun logIcon(type: String) = when {
    type.contains("fuel", ignoreCase = true) -> Icons.Default.LocalGasStation
    type.contains("maintenance", ignoreCase = true) -> Icons.Default.Build
    type.contains("clean", ignoreCase = true) -> Icons.Default.WaterDrop
    type.contains("part", ignoreCase = true) -> Icons.Default.Settings
    else -> Icons.Default.LocalParking
}

private fun logAccentColor(type: String) = when {
    type.contains("fuel", ignoreCase = true) -> androidx.compose.ui.graphics.Color(0xFFF4C542)
    type.contains("maintenance", ignoreCase = true) -> androidx.compose.ui.graphics.Color(0xFF7AA2FF)
    type.contains("clean", ignoreCase = true) -> androidx.compose.ui.graphics.Color(0xFF50C878)
    type.contains("part", ignoreCase = true) -> androidx.compose.ui.graphics.Color(0xFFB47DFF)
    else -> androidx.compose.ui.graphics.Color(0xFFFF6B6B)
}

fun money(value: Double): String = String.format(Locale.US, "%.2f", value)
