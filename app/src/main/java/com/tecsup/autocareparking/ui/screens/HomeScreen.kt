package com.tecsup.autocareparking.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tecsup.autocareparking.data.session.UserSessionState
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
    val context = LocalContext.current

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
                authError = error.message ?: "No se pudo iniciar sesion con Google"
            }
        }
    }

    fun openAuthSheet() {
        authMode = AuthMode.Login
        authError = null
        showAuthDialog = true
    }

    if (showAuthDialog) {
        if (uiState.session.isAuthenticated) {
            AccountDialog(
                session = uiState.session,
                authError = authError,
                authBusy = authBusy,
                onDismiss = { if (!authBusy) showAuthDialog = false },
                onLogout = {
                    scope.launch {
                        authBusy = true
                        viewModel.logout()
                        authBusy = false
                        showAuthDialog = false
                    }
                }
            )
        } else {
            AuthDialog(
                mode = authMode,
                name = name,
                email = email,
                password = password,
                authBusy = authBusy,
                authError = authError,
                isConfigured = uiState.session.isConfigured,
                onDismiss = { if (!authBusy) showAuthDialog = false },
                onModeChange = {
                    authMode = it
                    authError = null
                },
                onNameChange = { name = it },
                onEmailChange = { email = it },
                onPasswordChange = { password = it },
                onSubmit = {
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
                            authError = error.message ?: "No se pudo completar la operacion"
                        }
                    }
                },
                onGoogle = {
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
                }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    AppLogo(context = context)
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroCard(
                    carModel = uiState.carModel,
                    onOpenAccount = { openAuthSheet() },
                    onEditCar = onEditCar
                )
            }

            item {
                SectionHeader(title = "Resumen general", subtitle = "Tus datos mas importantes en un vistazo")
            }

            item {
                SummaryCard(
                    total = uiState.totalSpent,
                    nextMaintenanceKm = uiState.nextMaintenanceKm,
                    lastRouteVisited = uiState.lastRouteVisited
                )
            }

            item {
                SectionHeader(title = "Por categoria", subtitle = "Distribucion visual con colores e iconos")
            }

            item {
                CategorySummaryGrid(
                    fuel = uiState.fuelSpent,
                    maintenance = uiState.maintenanceSpent,
                    cleaning = uiState.cleaningSpent,
                    parts = uiState.partsSpent,
                    parking = uiState.parkingSpent
                )
            }

            item {
                SectionHeader(title = "Ultimos movimientos", subtitle = "Registros recientes con acceso rapido")
            }

            if (uiState.recentLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Aun no hay registros",
                        subtitle = "Agrega combustible, mantenimiento o parking para ver tu actividad aqui.",
                        icon = Icons.Default.EventNote
                    )
                }
            } else {
                items(uiState.recentLogs, key = { it.id }) { log ->
                    VehicleLogCard(log = log, onOpen = { onOpenLog(log.id) })
                }
            }
        }
    }
}

@Composable
private fun HeroCard(
    carModel: String,
    onOpenAccount: () -> Unit,
    onEditCar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Icon(
                            Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            carModel.ifBlank { "Auto sin registrar" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Modelo de auto",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onEditCar,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Editar auto")
                    }
                    Button(
                        onClick = onOpenAccount,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ver cuenta")
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    total: Double,
    nextMaintenanceKm: Int?,
    lastRouteVisited: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gasto total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "S/ ${money(total)}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Bolt,
                    label = "Proximo servicio",
                    value = nextMaintenanceKm?.let { "$it km" } ?: "Sin programar",
                    accent = Color(0xFFD4AF37)
                )
                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Place,
                    label = "Ultima ruta visitada",
                    value = lastRouteVisited,
                    accent = Color(0xFF4FA3FF)
                )
            }
        }
    }
}

@Composable
private fun MiniStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(10.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2
            )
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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            CategoryTile(Modifier.weight(1f), "Combustible", fuel, Icons.Default.LocalGasStation, Color(0xFFF4C542))
            CategoryTile(Modifier.weight(1f), "Mantenimiento", maintenance, Icons.Default.Build, Color(0xFF7AA2FF))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            CategoryTile(Modifier.weight(1f), "Limpieza", cleaning, Icons.Default.WaterDrop, Color(0xFF50C878))
            CategoryTile(Modifier.weight(1f), "Partes", parts, Icons.Default.Settings, Color(0xFFB47DFF))
        }
        CategoryTile(
            modifier = Modifier.fillMaxWidth(),
            title = "Parking",
            amount = parking,
            icon = Icons.Default.LocalParking,
            accent = Color(0xFFFF6B6B)
        )
    }
}

@Composable
private fun CategoryTile(
    modifier: Modifier = Modifier,
    title: String,
    amount: Double,
    icon: ImageVector,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.15f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "S/ ${money(amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(accent.copy(alpha = 0.18f))
            )
        }
    }
}

@Composable
private fun AppLogo(context: android.content.Context) {
    val logoRes = remember(context) {
        context.resources.getIdentifier("logo_carlth", "drawable", context.packageName)
    }

    if (logoRes != 0) {
        Image(
            painter = painterResource(logoRes),
            contentDescription = "Logo de Carlth",
            modifier = Modifier.height(34.dp)
        )
    } else {
        Text(
            "Carlth",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String, icon: ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(14.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AuthDialog(
    mode: AuthMode,
    name: String,
    email: String,
    password: String,
    authBusy: Boolean,
    authError: String?,
    isConfigured: Boolean,
    onDismiss: () -> Unit,
    onModeChange: (AuthMode) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onGoogle: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DialogHero(
                    title = if (mode == AuthMode.Login) "Iniciar sesion" else "Registrarse",
                    subtitle = if (mode == AuthMode.Login) "Accede con correo, Google o tu cuenta Firebase" else "Crea tu cuenta y activa la sincronizacion"
                )

                ModeToggle(
                    selectedMode = mode,
                    onModeChange = onModeChange
                )

                if (mode == AuthMode.Register) {
                    AuthField(
                        value = name,
                        onValueChange = onNameChange,
                        label = "Nombre",
                        leadingIcon = Icons.Default.Person
                    )
                }

                AuthField(
                    value = email,
                    onValueChange = onEmailChange,
                    label = "Correo",
                    leadingIcon = Icons.Default.Email
                )

                AuthField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "Contraseña",
                    leadingIcon = Icons.Default.Lock,
                    visualTransformation = PasswordVisualTransformation()
                )

                if (!isConfigured) {
                    InfoBanner(
                        icon = Icons.Default.Lock,
                        text = "Firebase aun no esta configurado. Cuando agregues tus credenciales, el acceso quedara activo."
                    )
                }

                authError?.let {
                    InfoBanner(
                        icon = Icons.Default.Build,
                        text = it,
                        accent = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    onClick = onSubmit,
                    enabled = !authBusy && isConfigured,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (authBusy) "Procesando..." else if (mode == AuthMode.Login) "Entrar" else "Crear cuenta")
                }

                GoogleActionButton(
                    onClick = onGoogle,
                    enabled = !authBusy,
                    label = if (mode == AuthMode.Login) "Continuar con Google" else "Registrarme con Google"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !authBusy) {
                        Text("Cerrar")
                    }
                    TextButton(
                        onClick = {
                            onModeChange(if (mode == AuthMode.Login) AuthMode.Register else AuthMode.Login)
                        },
                        enabled = !authBusy
                    ) {
                        Text(if (mode == AuthMode.Login) "Crear cuenta" else "Ya tengo cuenta")
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountDialog(
    session: UserSessionState,
    authError: String?,
    authBusy: Boolean,
    onDismiss: () -> Unit,
    onLogout: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DialogHero(
                    title = "Tu cuenta",
                    subtitle = "Tus datos se sincronizan en Firebase cuando inicias sesion"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            session.displayName.ifBlank { "Usuario" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            session.email.ifBlank { "Cuenta conectada" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccountRow(icon = Icons.Default.Lock, label = "Estado", value = "Sesión activa y sincronizada")
                        AccountRow(icon = Icons.Default.Email, label = "Correo", value = session.email.ifBlank { "No disponible" })
                    }
                }

                authError?.let {
                    InfoBanner(
                        icon = Icons.Default.Build,
                        text = it,
                        accent = MaterialTheme.colorScheme.error
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        enabled = !authBusy
                    ) {
                        Text("Cerrar")
                    }
                    Button(
                        onClick = onLogout,
                        modifier = Modifier.weight(1f),
                        enabled = !authBusy
                    ) {
                        Text(if (authBusy) "Saliendo..." else "Cerrar sesion")
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogHero(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.surface
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(54.dp)
            ) {
                Icon(
                    Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ModeToggle(
    selectedMode: AuthMode,
    onModeChange: (AuthMode) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        ToggleChip(
            text = "Iniciar sesion",
            selected = selectedMode == AuthMode.Login,
            modifier = Modifier.weight(1f),
            onClick = { onModeChange(AuthMode.Login) }
        )
        ToggleChip(
            text = "Registrarse",
            selected = selectedMode == AuthMode.Register,
            modifier = Modifier.weight(1f),
            onClick = { onModeChange(AuthMode.Register) }
        )
    }
}

@Composable
private fun ToggleChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null) },
        singleLine = true,
        visualTransformation = visualTransformation,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
private fun InfoBanner(
    icon: ImageVector,
    text: String,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent)
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun GoogleActionButton(
    onClick: () -> Unit,
    enabled: Boolean,
    label: String
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Color(0xFF1F1F1F),
            disabledContainerColor = Color.White.copy(alpha = 0.7f),
            disabledContentColor = Color(0xFF1F1F1F).copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Surface(
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "G",
                    color = Color(0xFF4285F4),
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AccountRow(icon: ImageVector, label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            modifier = Modifier.size(34.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        }
    }
}
