# AutoCare Parking: servicios y APIs conectadas

## Vista general

La app combina varios tipos de integración:

1. Servicios locales
2. Firebase
3. API de clima
4. API de IA
5. Mapas y rutas
6. Calendario del sistema
7. Capa de integración general

La idea clave es esta:

> La app usa Room para guardar datos localmente, Firebase para autenticación y sincronización, Open-Meteo para clima, OpenAI para el asistente, OpenStreetMap para mapas y el calendario de Android para recordatorios.

---

## 1. Servicios locales

**Archivos clave**

- `app/src/main/java/com/tecsup/autocareparking/data/local/*`
- `app/src/main/java/com/tecsup/autocareparking/data/repository/AutoRepository.kt`
- `app/src/main/java/com/tecsup/autocareparking/AutoCareAppContainer.kt`

**Bloque de código**

```kotlin
private val carModelFlow = MutableStateFlow(getCarModel())

fun observeCarModel(): StateFlow<String> = carModelFlow.asStateFlow()

fun saveCarModel(model: String) {
    val cleanModel = model.trim()
    preferences.edit().putString(KEY_CAR_MODEL, cleanModel).apply()
    carModelFlow.value = cleanModel
    pushSnapshotIfAuthenticated()
}

suspend fun clearLocalData() {
    vehicleLogDao.deleteAll()
    weatherCacheDao.deleteAll()
    preferences.edit()
        .putString(KEY_CAR_MODEL, "")
        .putString(KEY_CHAT_MESSAGES, "[]")
        .apply()
    carModelFlow.value = ""
}
```

```kotlin
private val database = AppDatabase.getInstance(context)

val autoRepository = AutoRepository(
    vehicleLogDao = database.vehicleLogDao(),
    weatherCacheDao = database.weatherCacheDao(),
    weatherApiService = RetrofitClient.weatherApi,
    preferences = preferences,
    sessionManager = sessionManager,
    cloudSyncService = cloudSyncService
)
```

**Qué hace**

- `Room` guarda los registros principales de la app.
- `SharedPreferences` guarda datos pequeños como el modelo del auto y los mensajes del chat.
- El repository concentra el acceso a esos datos.
- La app sigue funcionando sin internet.

**Cómo explicarlo**

> “La base de la app es local. Room guarda los datos principales y SharedPreferences guarda valores ligeros. Eso permite que la aplicación funcione offline.”

---

## 2. Firebase

**Archivos clave**

- `app/src/main/res/values/credentials.xml`
- `app/src/main/java/com/tecsup/autocareparking/data/session/FirebaseBootstrap.kt`
- `app/src/main/java/com/tecsup/autocareparking/data/session/FirebaseSessionManager.kt`
- `app/src/main/java/com/tecsup/autocareparking/data/cloud/CloudSyncService.kt`
- `app/src/main/java/com/tecsup/autocareparking/AutoCareAppContainer.kt`

**Bloque de código**

```kotlin
fun initialize(context: Context): Boolean {
    if (FirebaseApp.getApps(context).isNotEmpty()) return true

    val options = firebaseOptionsOrNull(context) ?: return false
    FirebaseApp.initializeApp(context, options)
    return FirebaseApp.getApps(context).isNotEmpty()
}
```

```kotlin
private val isConfigured = FirebaseBootstrap.initialize(appContext)
private val auth: FirebaseAuth? = if (isConfigured) FirebaseAuth.getInstance() else null

val sessionState: Flow<UserSessionState> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener {
        pushState()
    }
    auth.addAuthStateListener(listener)
    pushState()
    awaitClose { auth.removeAuthStateListener(listener) }
}
```

```kotlin
suspend fun loadSnapshot(uid: String): CloudSnapshot? {
    val db = firestore ?: return null
    val document = db.collection(COLLECTION_USERS).document(uid).get().await()
    return document.toObject(CloudSnapshot::class.java)
}

suspend fun saveSnapshot(uid: String, snapshot: CloudSnapshot) {
    val db = firestore ?: return
    db.collection(COLLECTION_USERS).document(uid).set(snapshot).await()
}
```

```kotlin
private val cloudSyncService = CloudSyncService(
    firestore = if (sessionManager.isCloudReady()) FirebaseFirestore.getInstance() else null
)
```

**Qué hace**

- `FirebaseBootstrap` inicializa Firebase con las credenciales del proyecto.
- `FirebaseAuth` controla login, registro, Google Sign-In y logout.
- `Firestore` guarda y recupera el snapshot del usuario.
- `AutoCareAppContainer` conecta Firebase con el resto de la app.
- Si Firebase no está listo, la app sigue en local.

**Cómo explicarlo**

> “Firebase se usa para autenticar usuarios y sincronizar datos en Firestore. Si no hay configuración, la app sigue normal con datos locales.”

---

## 3. API de clima

**Archivos clave**

- `app/src/main/java/com/tecsup/autocareparking/data/remote/RetrofitClient.kt`
- `app/src/main/java/com/tecsup/autocareparking/data/remote/WeatherApiService.kt`
- `app/src/main/java/com/tecsup/autocareparking/data/repository/AutoRepository.kt`
- `app/src/main/java/com/tecsup/autocareparking/viewmodel/RoutesViewModel.kt`

**Bloque de código**

```kotlin
val weatherApi: WeatherApiService by lazy {
    Retrofit.Builder()
        .baseUrl(WEATHER_BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WeatherApiService::class.java)
}
```

```kotlin
@GET("v1/forecast")
suspend fun getCurrentWeather(
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("current") current: String = "temperature_2m,precipitation,wind_speed_10m",
    @Query("timezone") timezone: String = "auto"
): WeatherResponse
```

```kotlin
val response = weatherApiService.getCurrentWeather(latitude, longitude)
WeatherCacheEntity(
    placeName = placeName,
    latitude = latitude,
    longitude = longitude,
    temperature = response.current.temperature,
    windSpeed = response.current.windSpeed,
    precipitation = response.current.precipitation
).also {
    weatherCacheDao.upsert(it)
    pushSnapshotIfAuthenticated()
}
```

```kotlin
repository.fetchWeather(
    placeName = "Lima",
    latitude = -12.0464,
    longitude = -77.0428
)
```

**Qué hace**

- `RetrofitClient` crea el cliente HTTP.
- `WeatherApiService` define la ruta de la API.
- El repository consulta el clima por coordenadas.
- Luego guarda el resultado en Room para usarlo offline.

**Cómo explicarlo**

> “El clima llega desde Open-Meteo por Retrofit. La app consulta por coordenadas, guarda el resultado y después lo reutiliza aunque no haya internet.”

---

## 4. API de IA

**Archivos clave**

- `app/src/main/java/com/tecsup/autocareparking/data/remote/OpenAiAssistantService.kt`
- `app/src/main/java/com/tecsup/autocareparking/viewmodel/AssistantViewModel.kt`

**Bloque de código**

```kotlin
val bodyJson = JSONObject()
    .put("model", BuildConfig.OPENAI_MODEL.trim())
    .put("instructions", contextPrompt)
    .put("input", userPrompt)
    .put("max_output_tokens", 800)
    .put("reasoning", JSONObject().put("effort", "minimal"))
    .put("text", JSONObject().put("verbosity", "low"))
```

```kotlin
val request = Request.Builder()
    .url("https://api.openai.com/v1/responses")
    .addHeader("Authorization", "Bearer $apiKey")
    .addHeader("Content-Type", "application/json")
    .post(bodyJson.toString().toRequestBody(mediaType))
    .build()
```

```kotlin
val result = openAiAssistantService.generateReply(
    userPrompt = question,
    contextPrompt = buildContextPrompt()
)
```

```kotlin
appendLine("Modelo del carro: $carModel")
appendLine(summarizeCosts(logs))
appendLine(summarizeMaintenance(logs))
appendLine(summarizeRoutes(logs))
appendLine(summarizeWeather(weather))
```

**Qué hace**

- La app arma un prompt con contexto real.
- Ese contexto incluye modelo del auto, gastos, clima y rutas.
- Luego manda la petición a OpenAI.
- La respuesta vuelve al chat del asistente.

**Cómo explicarlo**

> “OpenAI funciona como asistente inteligente. Yo preparo el contexto con datos de la app y la API devuelve la respuesta en lenguaje natural.”

---

## 5. Mapas y rutas

**Archivos clave**

- `app/src/main/java/com/tecsup/autocareparking/MainActivity.kt`
- `app/src/main/java/com/tecsup/autocareparking/ui/screens/RoutesScreen.kt`

**Bloque de código**

```kotlin
Configuration.getInstance().userAgentValue = packageName
```

```kotlin
AndroidView(
    factory = { mapContext ->
        MapView(mapContext).apply {
            setMultiTouchControls(true)
            controller.setZoom(14.0)
            controller.setCenter(GeoPoint(-12.0464, -77.0428))
        }
    },
    update = { mapView ->
        mapView.overlays.clear()
        combinedPlaces.forEach { place ->
            mapView.overlays.add(
                Marker(mapView).apply {
                    position = GeoPoint(place.latitude, place.longitude)
                    title = "${place.category}: ${place.name}"
                    snippet = place.address
                }
            )
        }
        mapView.invalidate()
    }
)
```

```kotlin
private fun routeIntent(query: String): Intent {
    val uri = Uri.parse("https://www.openstreetmap.org/search?query=${Uri.encode(query)}")
    return Intent(Intent.ACTION_VIEW, uri)
}
```

**Qué hace**

- `osmdroid` muestra el mapa libre con OpenStreetMap.
- Se agregan marcadores con sitios guardados y parkings.
- Para abrir rutas, la app usa `Intent.ACTION_VIEW`.
- No depende de Google Maps como API principal.

**Cómo explicarlo**

> “Los mapas se muestran con OpenStreetMap y osmdroid. Para rutas, la app abre una URL o un intent del sistema y deja que el usuario use la app de mapas que tenga instalada.”

---

## 6. Calendario del sistema

**Archivo clave**

- `app/src/main/java/com/tecsup/autocareparking/ui/screens/LogDetailScreen.kt`

**Bloque de código**

```kotlin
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
```

```kotlin
Button(
    onClick = { context.startActivity(calendarIntent(log)) },
    ...
) {
    Text("Agregar mantenimiento al calendario")
}
```

**Qué hace**

- Si el registro es de mantenimiento, la app prepara un evento.
- Ese evento se manda al calendario del celular.
- El usuario solo confirma y lo guarda.

**Cómo explicarlo**

> “El calendario se conecta por intent. La app arma el recordatorio y se lo pasa al sistema Android para que el usuario lo confirme.”

---

## 7. Capa de integración general

**Archivos clave**

- `app/src/main/java/com/tecsup/autocareparking/data/repository/AutoRepository.kt`
- `app/src/main/java/com/tecsup/autocareparking/viewmodel/HomeViewModel.kt`
- `app/src/main/java/com/tecsup/autocareparking/ui/navigation/AutoCareNavHost.kt`

**Bloque de código**

```kotlin
val uiState: StateFlow<HomeUiState> = combine(
    repository.observeLogs(),
    repository.observeLastWeather(),
    repository.observeCarModel(),
    repository.sessionState
) { logs, weather, carModel, session ->
    HomeUiState(
        carModel = carModel,
        recentLogs = logs.take(4),
        totalSpent = logs.sumOf { it.cost },
        lastWeather = weather,
        session = session
    )
}.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HomeUiState(carModel = repository.getCarModel())
)
```

```kotlin
LaunchedEffect(session.uid) {
    if (session.isAuthenticated) {
        runCatching {
            repository.loadAccountSnapshotOrStartEmpty()
        }
    }
}
```

**Qué hace**

- El repository decide si usar local, Firebase, Open-Meteo o OpenAI.
- Los ViewModels convierten esos datos en estado de UI.
- La navegación detecta la sesión y carga los datos correctos.
- La UI solo muestra información y dispara acciones.

**Cómo explicarlo**

> “La integración está centralizada. El repository une local, nube y APIs externas, y los ViewModels solo exponen estado a la pantalla.”

---

## Resumen oral corto

> “Mi app está conectada a varios servicios: localmente usa Room y SharedPreferences; en la nube usa Firebase Auth y Firestore; para clima usa Open-Meteo; para el asistente usa OpenAI; para mapas usa OpenStreetMap con osmdroid; y para recordatorios usa el calendario del sistema Android. Todo eso se coordina desde el repository y los ViewModels.”

