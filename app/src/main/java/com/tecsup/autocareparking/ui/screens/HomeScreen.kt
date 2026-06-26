package com.tecsup.autocareparking.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecsup.autocareparking.viewmodel.HomeViewModel
import kotlinx.coroutines.launch

private enum class AuthMode {
    Login,
    Register
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenLog: (Long) -> Unit,
    onEditCar: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var showAuthDialog by remember { mutableStateOf(false) }
    var authMode by remember { mutableStateOf(AuthMode.Login) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }
    var authBusy by remember { mutableStateOf(false) }

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        scope.launch {
            authBusy = true
            authError = null
            val signInResult = viewModel.signInWithGoogleIntent(result.data)
            authBusy = false
            signInResult.onSuccess {
                showAuthDialog = false
            }.onFailure { error ->
                authError = error.message ?: "No se pudo iniciar sesión con Google"
            }
        }
    }

    fun openAuthSheet() {
        authMode = AuthMode.Login
        authError = null
        if (uiState.session.isAuthenticated) {
            showAuthDialog = true
        } else {
            showAuthDialog = true
        }
    }

    if (showAuthDialog) {
        val isAuthenticated = uiState.session.isAuthenticated
        AlertDialog(
            onDismissRequest = {
                if (!authBusy) showAuthDialog = false
            },
            title = {
                Text(
                    if (isAuthenticated) "Tu cuenta"
                    else if (authMode == AuthMode.Login) "Iniciar sesión"
                    else "Registrarse"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isAuthenticated) {
                        Text(uiState.session.displayName.ifBlank { "Usuario" }, fontWeight = FontWeight.Bold)
                        Text(uiState.session.email.ifBlank { "Cuenta de Firebase" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tus datos se sincronizan en Firebase cuando inicias sesión y siguen en local si usas la app sin cuenta.")
                        authError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        if (authMode == AuthMode.Register) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Nombre") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Correo") },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Contraseña") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!uiState.session.isConfigured) {
                            Text(
                                "Firebase todavía no está configurado. Cuando pegues tus credenciales, el login y registro quedarán activos.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        authError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                if (isAuthenticated) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                authBusy = true
                                viewModel.logout()
                                authBusy = false
                                showAuthDialog = false
                            }
                        },
                        enabled = !authBusy
                    ) {
                        Text("Cerrar sesión")
                    }
                } else {
                    TextButton(
                        onClick = {
                            scope.launch {
                                authBusy = true
                                authError = null
                                val result = if (authMode == AuthMode.Login) {
                                    viewModel.signInWithEmail(email, password)
                                } else {
                                    viewModel.registerWithEmail(name, email, password)
                                }
                                authBusy = false
                                result.onSuccess {
                                    showAuthDialog = false
                                }.onFailure { error ->
                                    authError = error.message ?: "No se pudo completar la operación"
                                }
                            }
                        },
                        enabled = !authBusy && uiState.session.isConfigured
                    ) {
                        Text(if (authBusy) "Procesando..." else if (authMode == AuthMode.Login) "Entrar" else "Crear cuenta")
                    }
                }
            },
            dismissButton = {
                if (isAuthenticated) {
                    TextButton(onClick = { showAuthDialog = false }, enabled = !authBusy) {
                        Text("Cerrar")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                authMode = if (authMode == AuthMode.Login) AuthMode.Register else AuthMode.Login
                            },
                            enabled = !authBusy
                        ) {
                            Text(if (authMode == AuthMode.Login) "Crear cuenta" else "Ya tengo cuenta")
                        }
                        TextButton(
                            onClick = {
                                if (uiState.session.isConfigured) {
                                    val intent = viewModel.googleSignInIntent()
                                    if (intent != null) {
                                        googleLauncher.launch(intent)
                                    } else {
                                        authError = "Falta configurar el client id de Google."
                                    }
                                } else {
                                    authError = "Configura Firebase primero."
                                }
                            },
                            enabled = !authBusy
                        ) {
                            Text("Google")
                        }
                    }
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("OBSIDIAN GARAGE", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            uiState.carModel.ifBlank { "Auto sin registrar" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEditCar) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar Perfil", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { openAuthSheet() }) {
                        if (uiState.session.isAuthenticated) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Cuenta", tint = MaterialTheme.colorScheme.primary)
                        } else {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Iniciar sesión", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.background)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = "Carro",
                        modifier = Modifier.size(120.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SummaryCard(
                        carModel = uiState.carModel,
                        total = uiState.totalSpent,
                        nextMaintenanceKm = uiState.nextMaintenanceKm,
                        temperature = uiState.lastWeather?.temperature,
                        session = uiState.session
                    )
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    CategorySummaryGrid(
                        fuel = uiState.fuelSpent,
                        maintenance = uiState.maintenanceSpent,
                        cleaning = uiState.cleaningSpent,
                        parts = uiState.partsSpent,
                        parking = uiState.parkingSpent
                    )
                }
            }

            item {
                Text(
                    "Últimos movimientos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (uiState.recentLogs.isEmpty()) {
                item {
                    Text(
                        "Aún no hay gastos registrados.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(uiState.recentLogs, key = { it.id }) { log ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        VehicleLogCard(log = log, onOpen = { onOpenLog(log.id) })
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    carModel: String,
    total: Double,
    nextMaintenanceKm: Int?,
    temperature: Double?,
    session: com.tecsup.autocareparking.data.session.UserSessionState
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Column {
                    Text("Gasto Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("S/ ${money(total)}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            if (session.isAuthenticated) {
                AssistChip(
                    onClick = { },
                    label = { Text(session.displayName.ifBlank { "Sesión activa" }) }
                )
            } else {
                AssistChip(
                    onClick = { },
                    label = { Text("Modo local") }
                )
            }

            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Próximo Servicio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        nextMaintenanceKm?.let { "$it km" } ?: "Sin programar",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Clima Guardado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface)
                        Text(
                            temperature?.let { "$it°C" } ?: "--",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySummaryGrid(
    fuel: Double,
    maintenance: Double,
    cleaning: Double,
    parts: Double,
    parking: Double
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryItem(Modifier.weight(1f), "Combustible", fuel, Icons.Default.LocalGasStation, Color(0xFFD4AF37))
            CategoryItem(Modifier.weight(1f), "Mantenim.", maintenance, Icons.Default.Build, Color(0xFFAAAAAA))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryItem(Modifier.weight(1f), "Limpieza", cleaning, Icons.Default.WaterDrop, Color(0xFF4A90E2))
            CategoryItem(Modifier.weight(1f), "Partes", parts, Icons.Default.Settings, Color(0xFF8E44AD))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryItem(Modifier.weight(0.5f), "Parking", parking, Icons.Default.LocalParking, Color(0xFFE74C3C))
            Spacer(modifier = Modifier.weight(0.5f))
        }
    }
}

@Composable
private fun CategoryItem(modifier: Modifier = Modifier, title: String, amount: Double, icon: ImageVector, color: Color) {
    Card(
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.1f),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.padding(8.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("S/ ${money(amount)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
