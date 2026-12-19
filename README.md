# CandyTune

App Android de música con una identidad visual original, colorida y juguetona: luces, gradientes, sombras y controles con volumen visual. No usa personajes ni recursos de Pixar; “Pixar Candy” se toma como guía de tono visual amplio, no como copia de marca o arte.

## Estado real

**Prototipo inicial de interfaz**: pantalla Inicio Compose con mezcla destacada, tarjetas de mixes, lista reciente, mini reproductor y navegación. Los datos que aparecen son de muestra. Todavía no reproduce audio ni consulta motores remotos. No se ha compilado ni probado en dispositivo.

## Alcance solicitado

Música como experiencia principal y vista de video secundaria. Integraciones planificadas por adaptadores:

- Archivos locales (biblioteca del teléfono) y servidor propio compatible.
- Pipe / NewPipe Extractor (YouTube y YouTube Music; módulo opcional y sujeto a cambios del sitio y cumplimiento GPL-3.0).
- PeerTube, Bandcamp, SoundCloud y media.ccc.de según soporte y condiciones de cada plataforma.
- Jamendo y Audius, previa validación de las API, licencias de pistas y condiciones de uso.

Los motores externos no están implementados todavía. No se prometen descargas ni disponibilidad de contenido sin permiso; el reproductor y las fuentes se añadirán luego de validar licencias y APIs.

## Estructura

- `app/`: app Android nativa en Kotlin + Jetpack Compose.
- `docs/ROADMAP.md`: fases de construcción y criterios de integración.
- `preview/candytune-home.png`: maqueta visual, no captura de una app instalada.

## Build

Requiere Android SDK API 35 y JDK 17. Ejecuta `./gradlew assembleDebug`. El primer workflow de GitHub Actions compilará el APK de depuración al hacer push.
