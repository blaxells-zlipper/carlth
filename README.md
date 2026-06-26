# AutoCare Parking

Equipo: Mauricio Rojas y companero por definir.

Tematica elegida: control de auto, gastos, mantenimientos, rutas y parking.

AutoCare Parking permite registrar gastos de combustible, mantenimientos, limpieza, partes y garajes. La app funciona offline con Room, guarda el modelo del auto y agrega servicios online controlados para clima y rutas externas.

## Parte 1

- Jetpack Compose para toda la interfaz.
- Navigation Compose con argumento `logId` entre lista, detalle y formulario.
- MVVM: cada pantalla principal tiene ViewModel y expone estado con `StateFlow`.
- Room: CRUD completo sobre la entidad `VehicleLogEntity`.
- Retrofit: consumo de Open-Meteo `https://api.open-meteo.com/v1/forecast` con estados de carga y error.
- Repository: `AutoRepository` concentra Room y API para que los ViewModel no accedan directo a datos.
- Calendario: desde un mantenimiento se abre el calendario del sistema para programar recordatorio.
- HUD inferior: Inicio, Gastos, Asistente y Rutas.

## Pantallas

1. Inicio: resumen del modelo del auto, gasto total, categorias, proximo mantenimiento, clima guardado y ultimos movimientos.
2. Gastos: lista gastos con filtros por fecha desde/hasta, categorias y boton flotante para crear.
3. Asistente: chat local de apoyo para explicar el uso de la app segun el modelo del auto. La conexion real con IA queda fuera de Parte 1.
4. Rutas: muestra ultimo clima cacheado offline, actualiza clima online, lista servicios cercanos y abre rutas externas.
5. Detalle: recibe `logId`, muestra informacion, elimina, abre ruta online o agrega mantenimiento al calendario.
6. Formulario: crea y edita registros de gasto.

## Offline y online

- Offline: Room guarda registros, gastos, kilometraje, parkings y ultimo clima consultado.
- Offline: SharedPreferences guarda el modelo del auto.
- Offline: el mapa esquematico usa coordenadas guardadas y servicios precargados.
- Online: Open-Meteo actualiza el clima.
- Online: la ruta se abre con un Intent de navegacion usando destino o coordenadas guardadas.

## Produccion y configuracion

- Firebase queda activo cuando completes `app/src/main/res/values/credentials.xml` con:
  - `firebase_api_key`
  - `firebase_app_id`
  - `firebase_project_id`
  - `firebase_sender_id`
  - `firebase_storage_bucket`
  - `firebase_web_client_id`
- OpenAI queda activo cuando agregues `OPENAI_API_KEY` en `local.properties`.
- `OPENAI_MODEL` es opcional en `local.properties`; por defecto usa `gpt-5.5`.
- Si Firebase no esta configurado, la app sigue funcionando en modo local.
- Los mapas usan OpenStreetMap / osmdroid, sin costo de Google Maps.
- Los datos siguen guardandose localmente en Room; cuando hay sesion Firebase, se sincronizan con Firestore.
- La sesion se mantiene en el dispositivo por FirebaseAuth, asi que no dependes de volver a iniciar sesion cada vez.

## MVVM en 3 lineas

La vista dispara eventos como guardar, eliminar, actualizar clima o abrir rutas. El ViewModel actualiza su `UiState` y llama al Repository. El Repository decide si consulta Room o Retrofit y devuelve datos que recomponen automaticamente la UI al cambiar el `StateFlow`.

## Capturas

Agregar aqui las capturas finales antes de entregar:

- Inicio
- Gastos
- Asistente
- Rutas
- Detalle
- Formulario

## Comandos utiles

```powershell
.\gradlew.bat assembleDebug
```

APK generado:

```text
app/build/outputs/apk/debug/app-debug.apk
```
