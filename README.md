# YT Lite (Android 4.4.2+)

Cliente ligero de YouTube: búsqueda + reproductor. minSdk 19.
Usa NewPipeExtractor (datos), ExoPlayer (reproducción) y Conscrypt (TLS en KitKat).
No necesita cuenta de Google ni microG.

## Compilar el APK sin instalar nada (GitHub Actions)
1. Crea un repositorio en GitHub y sube TODO el contenido de esta carpeta
   (incluida la carpeta oculta `.github`).
2. Ve a la pestaña **Actions** → "Build APK" → espera a que termine (varios minutos).
3. Abre la ejecución y descarga el artefacto `ytlite-debug-apk` (un zip con el APK).
4. Copia el APK a la tablet, activa "Orígenes desconocidos" e instálalo.

## Compilar con Android Studio
Abre la carpeta, deja que sincronice Gradle y pulsa Run / Build APK.

## Ajustes útiles
- Calidad máxima: `MAX_HEIGHT` en `PlayerActivity.java` (480 por defecto; 360 si se traba).
- Si algo falla al compilar o reproducir, copia el mensaje de error y envíalo para corregirlo.
