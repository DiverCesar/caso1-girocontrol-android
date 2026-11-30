# Documentación Técnica de Arquitectura y Diseño: GiroControl (Caso 1)

**Stack:** Android Nativo (Java 17 bytecode target, XML con ViewBinding, Gradle 9.3.1, AGP 9.1.0, `minSdk 26`, `targetSdk 36`, `compileSdk 36`)  
**Paquete base:** `com.espe.girocontrol`  
**Arquitectura:** Clean Architecture + MVVM (`AndroidViewModel` + `LiveData` + `SQLiteOpenHelper` + `SensorManager`)

---

## 1. Árbol Completo de Archivos y Directorios

```text
GiroControl/
├── .gitignore
├── ARQUITECTURA_Y_DISENO.md
├── build.gradle
├── gradle.properties
├── gradlew
├── gradlew.bat
├── local.properties
├── settings.gradle
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
└── app/
    ├── build.gradle
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/espe/girocontrol/
        │   │   ├── core/
        │   │   │   └── Constants.java
        │   │   ├── domain/
        │   │   │   ├── model/
        │   │   │   │   ├── ActionLog.java
        │   │   │   │   ├── AxisType.java
        │   │   │   │   ├── EngineState.java
        │   │   │   │   ├── GyroReading.java
        │   │   │   │   └── TriggerResult.java
        │   │   │   ├── repository/
        │   │   │   │   └── ActionLogRepository.java
        │   │   │   └── usecase/
        │   │   │       └── GyroTriggerEngine.java
        │   │   ├── data/
        │   │   │   ├── launcher/
        │   │   │   │   └── AppIntentLauncher.java
        │   │   │   ├── local/
        │   │   │   │   └── ActionLogDbHelper.java
        │   │   │   ├── repository/
        │   │   │   │   └── ActionLogRepositoryImpl.java
        │   │   │   └── sensor/
        │   │   │       └── GyroSensorManager.java
        │   │   └── presentation/
        │   │       ├── customview/
        │   │       │   └── GyroRadarView.java
        │   │       ├── main/
        │   │       │   └── MainActivity.java
        │   │       ├── ui/
        │   │       │   ├── giroscopio/
        │   │       │   │   └── GiroscopioFragment.java
        │   │       │   ├── historial/
        │   │       │   │   ├── HistorialAdapter.java
        │   │       │   │   └── HistorialFragment.java
        │   │       │   └── inicio/
        │   │       │       └── InicioFragment.java
        │   │       └── viewmodel/
        │   │           └── GiroViewModel.java
        │   └── res/
        │       ├── color/
        │       │   └── color_bottom_nav.xml
        │       ├── drawable/
        │       │   ├── bg_alert_banner.xml
        │       │   ├── bg_axis_badge.xml
        │       │   ├── bg_bar_track.xml
        │       │   ├── bg_led_dot.xml
        │       │   ├── bg_status_pill.xml
        │       │   ├── bg_tactical_card.xml
        │       │   ├── ic_axis_x.xml
        │       │   ├── ic_axis_y.xml
        │       │   ├── ic_axis_z.xml
        │       │   ├── ic_crosshair.xml
        │       │   ├── ic_launcher_foreground.xml
        │       │   ├── ic_lock.xml
        │       │   ├── ic_nav_gyro.xml
        │       │   ├── ic_nav_history.xml
        │       │   ├── ic_nav_inicio.xml
        │       │   ├── ic_pause.xml
        │       │   ├── ic_radar_empty.xml
        │       │   ├── ic_trash.xml
        │       │   └── ic_warning.xml
        │       ├── layout/
        │       │   ├── activity_main.xml
        │       │   ├── fragment_giroscopio.xml
        │       │   ├── fragment_historial.xml
        │       │   ├── fragment_inicio.xml
        │       │   └── item_action_log.xml
        │       ├── menu/
        │       │   └── bottom_nav_menu.xml
        │       ├── mipmap-anydpi-v26/
        │       │   ├── ic_launcher.xml
        │       │   └── ic_launcher_round.xml
        │       └── values/
        │           ├── colors.xml
        │           ├── strings.xml
        │           ├── themes.xml
        └── test/
            └── java/com/espe/girocontrol/
                └── GyroTriggerEngineTest.java
```

---

## 2. Arquitectura Clean Architecture + MVVM en Android Nativo (Java + XML)

La aplicación separa responsabilidades en cuatro capas con regla de dependencia estricta hacia el dominio (`presentation -> domain <- data`):

1. **Capa `core/`:** Centraliza constantes de calibración (`THRESHOLD_SOFT_RAD_S`, `THRESHOLD_NORMAL_RAD_S`, `THRESHOLD_STRONG_RAD_S`, `STABILITY_THRESHOLD_RAD_S`, `STABILITY_WINDOW_MS`), identificadores de paquetes/Intents y metadatos del esquema SQLite en `Constants.java`.
2. **Capa `domain/` (Java puro, sin imports `android.*`):**
   - **Modelos:** `AxisType`, `EngineState`, `GyroReading`, `TriggerResult` y `ActionLog`.
   - **Puerto de repositorio:** `ActionLogRepository` define el contrato de persistencia (`insertLog`, `getAllLogs`, `clearAllLogs`, `getLogCount`).
   - **Caso de uso / Motor de decisión:** `GyroTriggerEngine` encapsula la máquina de estados finita (`READY`, `LOCKED_COOLDOWN`, `PAUSED`, `SENSOR_MISSING`), cálculo de eje predominante, umbrales y ventana de histéresis. Al no depender de Android SDK, es verificable de forma determinista mediante JUnit 4 en JVM local.
3. **Capa `data/`:**
   - **Sensor:** `GyroSensorManager` encapsula `SensorManager`, `Sensor.TYPE_GYROSCOPE` y `SensorEventListener` a frecuencia `SENSOR_DELAY_GAME`, convirtiendo el timestamp monotónico (`event.timestamp / 1_000_000L`) en `GyroReading`.
   - **Persistencia local:** `ActionLogDbHelper` (`SQLiteOpenHelper`) y `ActionLogRepositoryImpl` implementan `ActionLogRepository`.
   - **Lanzador de aplicaciones:** `AppIntentLauncher` construye y ejecuta los `Intent` hacia Word, navegador web y reproductor multimedia con captura de excepciones y verificación previa de disponibilidad.
4. **Capa `presentation/` (MVVM + ViewBinding):**
   - `GiroViewModel` (`AndroidViewModel`) actúa como único coordinador reactivo entre `GyroSensorManager`, `GyroTriggerEngine`, `AppIntentLauncher` y `ActionLogRepository`, exponiendo `LiveData` inmutables (`currentReading`, `engineState`, `activationThreshold`, `sensorAvailable`, `sensorName`, `monitoringActive`, `triggerEvent`, `actionLogs`, `appAvailability`). Las operaciones SQLite corren en un `ExecutorService` dedicado fuera del hilo principal.
   - `MainActivity` hospeda el `BottomNavigationView` sincronizado con tres fragmentos persistidos en memoria (`InicioFragment`, `GiroscopioFragment`, `HistorialFragment`) mediante `show`/`hide` y enlaza `onResume()`/`onPause()` al flujo del sensor.

---

## 3. Trazabilidad de las 8 Reglas de Negocio (Caso 1)

| # | Regla de Negocio | Clase y Método Exacto | Comportamiento Técnico Implementado |
|---|---|---|---|
| 1 | Verificación de hardware | `GyroSensorManager.isGyroscopeAvailable()`, `GyroTriggerEngine.setSensorAvailable()`, `GiroViewModel.checkSensorHardware()` | Consulta `sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null` al iniciar el `ViewModel` y en `onResume()`. Si es `false`, fija `EngineState.SENSOR_MISSING`, desactiva el botón `ACTIVAR/PAUSAR`, actualiza el LED a rojo (`SIN GIROSCOPIO`) y muestra banner de aviso sin excepciones. |
| 2 | Umbral de activación | `GyroTriggerEngine.processReading()`, `GiroViewModel.setSensitivityThreshold()` | Evalúa `peak >= activationThresholdRadS` sobre `max(|X|, |Y|, |Z|)`. Valor por defecto `2.8 rad/s`, ajustable en vivo desde `InicioFragment` entre `2.0`, `2.8` y `3.8 rad/s`. |
| 3 | Bloqueo anti-repetición | `GyroTriggerEngine.processReading()` | Al producirse un disparo (`triggered = true`), el motor transiciona inmediatamente a `EngineState.LOCKED_COOLDOWN`, bloqueando cualquier nuevo disparo aunque las lecturas posteriores sigan por encima del umbral. |
| 4 | Retorno obligatorio a posición estable (Histéresis) | `GyroTriggerEngine.processReading()` | En `LOCKED_COOLDOWN` exige que `|X| < 0.45 && |Y| < 0.45 && |Z| < 0.45 rad/s` de forma continua durante `>= 350 ms`. Si cualquier eje supera `0.45 rad/s` antes de completar la ventana, `stabilityStartTimestampMs` se reinicia a `-1`. |
| 5 | Control de Microsoft Word no instalado | `AndroidManifest.xml` (`<queries>`), `AppIntentLauncher.launchWord()`, `GiroscopioFragment.observeViewModel()` | Declara `<package android:name="com.microsoft.office.word" />`. Si `getLaunchIntentForPackage(...)` retorna `null` o falla, `LaunchOutcome` devuelve `launched = false` y `estado = "No instalada"`, mostrando inmediatamente el banner táctico `llAlertBanner` sin cerrar la app. |
| 6 | Apertura de Google / Navegador | `AppIntentLauncher.launchBrowser()` | Ejecuta `Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))` con `FLAG_ACTIVITY_NEW_TASK` protegido con `try/catch (ActivityNotFoundException)`. |
| 7 | Apertura de Multimedia | `AppIntentLauncher.launchMediaPlayer()` | Intenta `Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)` verificando `resolveActivity(pm)`; si falla o no resuelve, aplica fallback a `Intent(Intent.ACTION_VIEW)` con tipo MIME `audio/*` y captura `ActivityNotFoundException`. |
| 8 | Registro persistente en Historial SQLite | `ActionLogDbHelper.onCreate()`, `ActionLogRepositoryImpl.insertLog()`, `GiroViewModel.handleTriggeredAction()` | Cada disparo inserta en SQLite (`action_logs`) los campos `fecha` (`dd/MM/yyyy`), `hora` (`HH:mm:ss`), `eje` (`X`/`Y`/`Z`), `aplicacion`, `estado` (`Abierta` o `No instalada`) y `pico_rad_s` en hilo secundario. |

---

## 4. Funcionamiento Matemático y Máquina de Estados de `GyroTriggerEngine`

### 4.1 Selección de Eje Predominante
Dada una lectura instantánea $(x, y, z) \in \mathbb{R}^3$ en rad/s:

$$\text{abs}_x = |x|, \quad \text{abs}_y = |y|, \quad \text{abs}_z = |z|$$

$$\text{eje} = \begin{cases} \text{NONE} & \text{si } \text{abs}_x = \text{abs}_y = \text{abs}_z = 0 \\ \text{X} & \text{si } \text{abs}_x \ge \text{abs}_y \land \text{abs}_x \ge \text{abs}_z \\ \text{Y} & \text{si } \text{abs}_y \ge \text{abs}_x \land \text{abs}_y \ge \text{abs}_z \\ \text{Z} & \text{en otro caso} \end{cases}$$

La magnitud pico evaluada es $p = \max(\text{abs}_x, \text{abs}_y, \text{abs}_z)$.

### 4.2 Máquina de Estados Finita (FSM)
El motor utiliza `EngineState`:
- `SENSOR_MISSING`: Hardware ausente; toda entrada retorna `triggered = false`.
- `PAUSED`: Hardware presente pero monitoreo desarmado por el usuario (`monitoringEnabled = false`); retorna `triggered = false` mientras la UI sigue graficando telemetría en vivo.
- `READY`: Armado y esperando que $p \ge \theta_{\text{act}}$ ($\theta_{\text{act}} \in \{2.0, 2.8, 3.8\}$ rad/s). Al cumplirse, emite `TriggerResult(true, eje, p, LOCKED_COOLDOWN)` y pasa a `LOCKED_COOLDOWN`.
- `LOCKED_COOLDOWN` (equivalente funcional a `LOCKED_WAITING_STABILITY`): Bloquea todo disparo hasta verificar estabilidad simultánea de los tres ejes:

$$\text{estable}(t) \iff |x(t)| < 0.45 \;\land\; |y(t)| < 0.45 \;\land\; |z(t)| < 0.45$$

Cuando $\text{estable}(t)$ se cumple por primera vez se fija $t_0 = t$. Si en una lectura posterior algún eje alcanza $\ge 0.45$ rad/s, se invalida $t_0 = -1$. Solo cuando $\text{estable}(t)$ permanece verdadero de forma ininterrumpida hasta cumplir $t - t_0 \ge 350\text{ ms}$, el estado regresa a `READY`.

---

## 5. Permisos, `<queries>` en `AndroidManifest.xml` y Diseño de Intents

### 5.1 Declaraciones en `AndroidManifest.xml`
- `<uses-feature android:name="android.hardware.sensor.gyroscope" android:required="false" />`: permite instalar la app en dispositivos sin giroscopio físico para validar el estado degradado `SIN GIROSCOPIO`.
- `<uses-permission android:name="android.permission.VIBRATE" />`: habilita retroalimentación háptica al cruzar el umbral.
- `<queries>` (visibilidad de paquetes en Android 11+ / API 30+):
  - `<package android:name="com.microsoft.office.word" />`
  - `<intent>` `ACTION_VIEW` con `android:scheme="https"`
  - `<intent>` `ACTION_MAIN` con `android:name="android.intent.category.APP_MUSIC"`
  - `<intent>` `ACTION_VIEW` con `android:mimeType="audio/*"`

### 5.2 Resolución de Intents en `AppIntentLauncher`
- **Eje X:** `PackageManager.getLaunchIntentForPackage("com.microsoft.office.word")`. Si es `null` o lanza `ActivityNotFoundException`/`SecurityException`, retorna `LaunchOutcome(false, "Microsoft Word", "No instalada", ...)`.
- **Eje Y:** `Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))` con `FLAG_ACTIVITY_NEW_TASK`.
- **Eje Z:** `Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)` verificado con `resolveActivity(pm)`; en ausencia de resultado o excepción, fallback automático a `Intent(Intent.ACTION_VIEW)` con `setType("audio/*")`.

---

## 6. Esquema de Base de Datos SQLite (`ActionLogDbHelper`)

Base de datos local: `girocontrol.db` (versión `1`), tabla `action_logs`:

| Columna | Tipo SQLite | Restricciones | Descripción |
|---|---|---|---|
| `id` | `INTEGER` | `PRIMARY KEY AUTOINCREMENT` | Identificador autoincremental del registro |
| `fecha` | `TEXT` | `NOT NULL` | Fecha en formato `dd/MM/yyyy` |
| `hora` | `TEXT` | `NOT NULL` | Hora en formato `HH:mm:ss` |
| `eje` | `TEXT` | `NOT NULL` | Eje predominante (`X`, `Y`, `Z`) |
| `aplicacion` | `TEXT` | `NOT NULL` | Nombre de destino (`Microsoft Word`, `Navegador Web`, `Reproductor Media`) |
| `estado` | `TEXT` | `NOT NULL` | Resultado (`Abierta` o `No instalada`) |
| `pico_rad_s` | `REAL` | `NOT NULL` | Magnitud pico registrada en `rad/s` |

Consultas ordenadas de forma descendente por `id DESC` (`ActionLogRepositoryImpl.getAllLogs()`).

---

## 7. Diseño Técnico de UI Personalizada (`GAME_HUD_UI` y `GyroRadarView`)

- **Paleta Dark Tactical Cockpit (`colors.xml`):**
  - Fondo cockpit: `#0B0F17` | Paneles/Tarjetas: `#131A26` (borde `1dp` en `#233044`, radio `12dp`, elevación `0dp`)
  - Navegación inferior: `#0F1622` con divisor superior `1dp` en `#233044` e indicador activo `#38BDF8`
  - Eje X: `#38BDF8` | Eje Y: `#22C55E` | Eje Z: `#F59E0B` | Bloqueo/Alerta: `#EF4444`
  - Texto primario: `#F1F5F9` | Secundario: `#94A3B8`
  - Tipografía numérica: `fontFamily="monospace"` y `textStyle="bold"` en valores en rad/s, umbrales y timestamps.
- **Componente Canvas `GyroRadarView`:**
  - Interpolación exponencial por frame (`lerp = 0.28f`) con `postInvalidateOnAnimation()` sobre fondo circular `#0F1622`, retícula cardinal/diagonal (`#1E293B`), anillo interno discontinuo de estabilidad (`0.45 rad/s`) y anillo externo dinámico proporcional al umbral configurado (`2.0 / 2.8 / 3.8 rad/s` sobre escala `5.0 rad/s`).
  - Núcleo vectorial con halo y línea radial desde el origen, arco lateral en `#F59E0B` para magnitud en eje Z y cambio dinámico de color según eje predominante / estado.
  - Al disparar, `triggerShockwave(AxisType)` lanza un `ValueAnimator` (`550 ms`, `DecelerateInterpolator`) que expande un anillo con desvanecimiento alfa en el color del eje disparado, combinado con vibración táctil (`VibrationEffect.createOneShot(70L, DEFAULT_AMPLITUDE)` + `HapticFeedbackConstants.LONG_PRESS`) y pulso alfa en la píldora de estado (`ObjectAnimator` infinito en `GiroscopioFragment`).

---

## 8. Fragmentos de Código Clave

### 8.1 `GyroTriggerEngine.processReading(...)`
```java
        if (currentState == EngineState.LOCKED_COOLDOWN) {
            boolean allAxesStable = absX < stabilityThresholdRadS
                    && absY < stabilityThresholdRadS
                    && absZ < stabilityThresholdRadS;
            if (allAxesStable) {
                if (stabilityStartTimestampMs < 0L) {
                    stabilityStartTimestampMs = reading.getTimestampMs();
                } else {
                    long stableDuration = reading.getTimestampMs() - stabilityStartTimestampMs;
                    if (stableDuration >= stabilityWindowMs) {
                        currentState = EngineState.READY;
                        stabilityStartTimestampMs = -1L;
                    }
                }
            } else {
                stabilityStartTimestampMs = -1L;
            }
            float currentMax = Math.max(absX, Math.max(absY, absZ));
            return new TriggerResult(false, AxisType.NONE, currentMax, currentState);
        }

        AxisType predominantAxis = resolvePredominantAxis(absX, absY, absZ);
        float peak = getAxisMagnitude(predominantAxis, absX, absY, absZ);

        if (peak >= activationThresholdRadS && predominantAxis != AxisType.NONE) {
            currentState = EngineState.LOCKED_COOLDOWN;
            stabilityStartTimestampMs = -1L;
            return new TriggerResult(true, predominantAxis, peak, currentState);
        }
```

### 8.2 `AppIntentLauncher.launchMediaPlayer()`
```java
    private LaunchOutcome launchMediaPlayer() {
        PackageManager pm = appContext.getPackageManager();
        Intent primaryIntent = buildPrimaryMediaIntent();
        if (pm != null && primaryIntent.resolveActivity(pm) != null) {
            try {
                appContext.startActivity(primaryIntent);
                return new LaunchOutcome(true, Constants.APP_NAME_MEDIA, Constants.STATUS_OPENED, null);
            } catch (ActivityNotFoundException ignored) {
                // Continuar al fallback de audio/*
            }
        }

        Intent fallbackIntent = buildFallbackMediaIntent();
        try {
            appContext.startActivity(fallbackIntent);
            return new LaunchOutcome(true, Constants.APP_NAME_MEDIA, Constants.STATUS_OPENED, null);
        } catch (ActivityNotFoundException ex) {
            return new LaunchOutcome(
                    false,
                    Constants.APP_NAME_MEDIA,
                    Constants.STATUS_NOT_INSTALLED,
                    "No se encontró reproductor multimedia compatible."
            );
        }
    }
```

### 8.3 `ActionLogDbHelper` (Creación de tabla SQLite)
```java
    private static final String SQL_CREATE_ENTRIES =
            "CREATE TABLE " + Constants.TABLE_ACTION_LOGS + " ("
                    + Constants.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + Constants.COL_FECHA + " TEXT NOT NULL, "
                    + Constants.COL_HORA + " TEXT NOT NULL, "
                    + Constants.COL_EJE + " TEXT NOT NULL, "
                    + Constants.COL_APLICACION + " TEXT NOT NULL, "
                    + Constants.COL_ESTADO + " TEXT NOT NULL, "
                    + Constants.COL_PICO_RAD_S + " REAL NOT NULL)";
```

---

## 9. Evidencia de Pruebas Unitarias y Compilación por Consola

### 9.1 Ejecución de `./gradlew test --console=plain`
```text
> Task :app:compileDebugUnitTestJavaWithJavac
> Task :app:testDebugUnitTest
> Task :app:test

BUILD SUCCESSFUL in 3m 54s
24 actionable tasks: 24 executed
```

Reporte XML generado (`app/build/test-results/testDebugUnitTest/TEST-com.espe.girocontrol.GyroTriggerEngineTest.xml`):
```xml
<testsuite name="com.espe.girocontrol.GyroTriggerEngineTest" tests="5" skipped="0" failures="0" errors="0" timestamp="2026-11-30T08:00:03.387Z" hostname="fedora" time="0.099">
  <testcase name="movimientosInferioresAlUmbralSonIgnorados" classname="com.espe.girocontrol.GyroTriggerEngineTest" time="0.01"/>
  <testcase name="desbloqueoExclusivoTrasEstabilidadContinuaDuranteVentanaConfirmacion" classname="com.espe.girocontrol.GyroTriggerEngineTest" time="0.002"/>
  <testcase name="seleccionaCorrectamenteEjePredominanteX_Y_Z" classname="com.espe.girocontrol.GyroTriggerEngineTest" time="0.002"/>
  <testcase name="comportamientoSeguroSinSensorDeGiroscopio" classname="com.espe.girocontrol.GyroTriggerEngineTest" time="0.003"/>
  <testcase name="bloqueoEstrictoAntiRepeticionMientrasMovimientoContinuaSobreUmbral" classname="com.espe.girocontrol.GyroTriggerEngineTest" time="0.003"/>
</testsuite>
```

### 9.2 Ejecución de `./gradlew assembleDebug --console=plain`
```text
> Task :app:packageDebug
> Task :app:createDebugApkListingFileRedirect
> Task :app:assembleDebug

BUILD SUCCESSFUL in 3m 12s
35 actionable tasks: 16 executed, 19 up-to-date
```

Artefacto APK generado:
- Ruta: `/home/devcesar/Documents/ProyectosFlutter/GiroControl/app/build/outputs/apk/debug/app-debug.apk`
- Tamaño: `6079838` bytes (`5.80 MB`)
