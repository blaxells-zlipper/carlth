package com.tecsup.autocareparking.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tecsup.autocareparking.data.local.LOG_CLEANING
import com.tecsup.autocareparking.data.local.LOG_FUEL
import com.tecsup.autocareparking.data.local.LOG_MAINTENANCE
import com.tecsup.autocareparking.data.local.LOG_PARTS
import com.tecsup.autocareparking.data.local.LOG_PARKING
import com.tecsup.autocareparking.viewmodel.LogFormViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogFormScreen(
    viewModel: LogFormViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (uiState.isEditing) "Editar registro" else "Nuevo registro",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Completa los datos con una vista por secciones",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FormHeroCard(
                title = uiState.title.ifBlank { "Registro en borrador" },
                category = uiState.type,
                isEditing = uiState.isEditing
            )

            FormSection(
                title = "Datos principales",
                subtitle = "Selecciona la categoria y escribe el titulo"
            ) {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = viewModel::onTitleChange,
                    label = { Text("Título") },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                    singleLine = true,
                    isError = uiState.errorMessage != null,
                    supportingText = { uiState.errorMessage?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                CategorySelector(
                    selected = uiState.type,
                    onSelected = viewModel::onTypeChange
                )

                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = { Text("Descripción opcional") },
                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            FormSection(
                title = "Importe y fecha",
                subtitle = "Los datos que más impactan el resumen"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        modifier = Modifier.weight(1f),
                        value = uiState.cost,
                        onValueChange = viewModel::onCostChange,
                        label = "Costo S/",
                        icon = Icons.Default.AttachMoney
                    )
                    FormTextField(
                        modifier = Modifier.weight(1f),
                        value = uiState.odometerKm,
                        onValueChange = viewModel::onOdometerChange,
                        label = "Kilometraje",
                        icon = Icons.Default.Speed
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormTextField(
                        modifier = Modifier.weight(1f),
                        value = uiState.date,
                        onValueChange = viewModel::onDateChange,
                        label = "Fecha",
                        icon = Icons.Default.CalendarMonth
                    )
                    FormTextField(
                        modifier = Modifier.weight(1f),
                        value = uiState.locationName,
                        onValueChange = viewModel::onLocationChange,
                        label = "Ubicación",
                        icon = Icons.Default.LocationOn
                    )
                }
            }

            if (uiState.type == LOG_MAINTENANCE) {
                FormSection(
                    title = "Detalles de mantenimiento",
                    subtitle = "Calcula el siguiente servicio sin hacerlo manualmente"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FormTextField(
                            modifier = Modifier.weight(1f),
                            value = uiState.maintenanceEveryKm,
                            onValueChange = viewModel::onMaintenanceEveryKmChange,
                            label = "Cada KM",
                            icon = Icons.Default.Build
                        )
                        FormTextField(
                            modifier = Modifier.weight(1f),
                            value = uiState.nextMaintenanceKm,
                            onValueChange = viewModel::onNextMaintenanceKmChange,
                            label = "Próximo KM",
                            icon = Icons.Default.DirectionsCar
                        )
                    }
                }
            }

            if (uiState.type == LOG_PARKING) {
                FormSection(
                    title = "Coordenadas",
                    subtitle = "Guarda la ubicación exacta del parking"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FormTextField(
                            modifier = Modifier.weight(1f),
                            value = uiState.latitude,
                            onValueChange = viewModel::onLatitudeChange,
                            label = "Latitud",
                            icon = Icons.Default.LocationOn
                        )
                        FormTextField(
                            modifier = Modifier.weight(1f),
                            value = uiState.longitude,
                            onValueChange = viewModel::onLongitudeChange,
                            label = "Longitud",
                            icon = Icons.Default.LocationOn
                        )
                    }
                }
            }

            Button(
                onClick = { viewModel.saveLog(onSaved) },
                enabled = !uiState.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(10.dp))
                Text(if (uiState.isSaving) "Guardando..." else "Confirmar registro", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FormHeroCard(title: String, category: String, isEditing: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(14.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (isEditing) "Editando un movimiento existente" else "Creando un nuevo movimiento",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Text(
                    category,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FormSection(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            content()
        }
    }
}

@Composable
private fun CategorySelector(
    selected: String,
    onSelected: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(
            listOf(
                CategoryChip(LOG_FUEL, Icons.Default.LocalGasStation),
                CategoryChip(LOG_MAINTENANCE, Icons.Default.Build),
                CategoryChip(LOG_CLEANING, Icons.Default.CleaningServices),
                CategoryChip(LOG_PARTS, Icons.Default.Settings),
                CategoryChip(LOG_PARKING, Icons.Default.LocalParking)
            )
        ) { chip ->
            val isSelected = selected == chip.type
            FilterChip(
                selected = isSelected,
                onClick = { onSelected(chip.type) },
                label = { Text(chip.type, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                leadingIcon = {
                    Icon(
                        chip.icon,
                        contentDescription = null
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}

@Composable
private fun FormTextField(
    modifier: Modifier = Modifier,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

private data class CategoryChip(
    val type: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
