# StreamTV — App IPTV para Android

App Android con interfaz estilo Apple TV para reproducir listas IPTV en formato Xtream Codes.
Soporta TV en vivo, Películas y Series con audio dual y selección de subtítulos.

---

## Requisitos

- Android Studio Hedgehog (2023.1) o superior
- Android SDK 34
- Kotlin 1.9+
- Java 17
- Dispositivo/emulador con Android 6.0+ (API 23)

---

## Estructura del proyecto

```
IPTVApp/
├── app/
│   ├── src/main/
│   │   ├── java/com/iptvapp/
│   │   │   ├── IPTVApplication.kt          ← Hilt App
│   │   │   ├── data/
│   │   │   │   ├── api/
│   │   │   │   │   ├── XtreamApiService.kt ← Retrofit API
│   │   │   │   │   └── NetworkModule.kt    ← Hilt DI + SessionManager
│   │   │   │   ├── models/
│   │   │   │   │   └── Models.kt           ← Data classes
│   │   │   │   └── repository/
│   │   │   │       └── IPTVRepository.kt   ← Repositorio principal
│   │   │   └── ui/
│   │   │       ├── login/
│   │   │       │   ├── LoginActivity.kt
│   │   │       │   └── LoginViewModel.kt
│   │   │       ├── home/
│   │   │       │   ├── HomeActivity.kt
│   │   │       │   ├── HomeViewModel.kt
│   │   │       │   ├── TabAdapter.kt
│   │   │       │   ├── CategoryAdapter.kt
│   │   │       │   └── ContentGridAdapter.kt
│   │   │       └── player/
│   │   │           ├── PlayerActivity.kt   ← ExoPlayer + dual audio + subs
│   │   │           └── PlayerViewModel.kt
│   │   ├── res/
│   │   │   ├── layout/                     ← XML layouts
│   │   │   ├── drawable/                   ← Gradientes, iconos, selectores
│   │   │   └── values/                     ← Colors, strings, themes
│   │   └── AndroidManifest.xml
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── gradle.properties
```

---

## Cómo abrir en Android Studio

1. Abre **Android Studio**
2. Selecciona **File → Open**
3. Navega a la carpeta `IPTVApp/` y ábrela
4. Espera a que Gradle sincronice (puede tomar 2-5 minutos la primera vez)
5. Conecta un dispositivo Android o inicia el emulador
6. Presiona **Run ▶** (Shift+F10)

---

## Funcionalidades

### Login
- Pantalla oscura estilo Apple TV con tarjeta central
- Guarda credenciales con DataStore (auto-login en sesiones futuras)
- Servidor configurado: `http://streamsv.com:8080`
- Validación de cuenta activa vía API Xtream Codes

### Home
- **3 secciones**: En Vivo, Películas, Series
- **Banner destacado** con backdrop, título, descripción y botón Reproducir
- **Filtro por categorías** horizontal (deslizable)
- **Grid de contenido** 5 columnas con thumbnails, título y año
- Animación de escala en foco (compatible con control remoto TV)
- Badge "EN VIVO" rojo en canales en directo

### Reproductor
- **ExoPlayer / Media3** con soporte HLS, DASH y MP4/MKV
- **Audio dual**: detecta automáticamente todos los tracks de audio
  - Diálogo para seleccionar: Español, Inglés, Latam, etc.
- **Subtítulos**: detecta tracks embebidos + archivos externos
  - Opción "Sin subtítulos" incluida
- Controles personalizados estilo Apple TV (aparecen/ocultan con tap)
- Barra de progreso con seek
- Adelantar/retroceder 10 segundos
- Compatible con controles de TV (D-Pad, botones de media)
- Modo pantalla completa sin notch/bordes

---

## Configuración del servidor

El servidor está hardcodeado en `NetworkModule.kt`:

```kotlin
// NetworkModule.kt línea 43
.baseUrl("http://streamsv.com:8080/")
```

Y en `IPTVRepository.kt`:
```kotlin
private val serverUrl = "http://streamsv.com:8080"
```

Para cambiar de servidor, modifica ambos valores.

---

## URLs generadas por la app

La app construye las URLs de streaming así:

| Tipo | URL |
|------|-----|
| TV en vivo | `http://streamsv.com:8080/live/{user}/{pass}/{id}.m3u8` |
| Película | `http://streamsv.com:8080/movie/{user}/{pass}/{id}.{ext}` |
| Episodio | `http://streamsv.com:8080/series/{user}/{pass}/{id}.{ext}` |

---

## Dependencias principales

| Librería | Versión | Uso |
|----------|---------|-----|
| Media3 ExoPlayer | 1.2.1 | Reproducción HLS/DASH/MP4 |
| Retrofit | 2.9.0 | Llamadas API Xtream Codes |
| Hilt | 2.48 | Inyección de dependencias |
| Glide | 4.16.0 | Carga de imágenes |
| DataStore | 1.0.0 | Persistencia de sesión |
| Material 3 | 1.11.0 | Componentes UI |

---

## Permisos requeridos

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

---

## Notas técnicas

- **Audio dual**: ExoPlayer detecta automáticamente múltiples tracks de audio. 
  El `DefaultTrackSelector` prioriza español por defecto. El usuario puede cambiarlo
  en tiempo real desde el reproductor sin interrumpir la reproducción.

- **Subtítulos**: Soporta subtítulos embebidos en el contenedor (MKV, MP4, HLS) y
  también pistas de texto externas. El renderizador de subtítulos de Media3 maneja
  SRT, WebVTT, TTML y SSA/ASS.

- **TV remoto**: Los eventos `KeyEvent` del D-Pad están manejados en `PlayerActivity`
  para navegación sin pantalla táctil.

- **Leanback**: El manifest declara soporte para Android TV Launcher.
