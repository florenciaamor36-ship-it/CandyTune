# CandyTune

App Android de música y video de **La Clave Argentina**, con identidad propia, una estética maximalista de caramelo brillante y controles visualmente volumétricos. La referencia de textura es el acabado azucarado, acolchado y lustroso de juegos candy; no se reutilizan logos, personajes, interfaz ni recursos de Candy Crush Saga o Pixar.

## Estado real

**Prototipo inicial de interfaz**: pantalla Inicio Compose con mezcla destacada, tarjetas de mixes, lista reciente, mini reproductor y navegación. Los datos que aparecen son de muestra. Todavía no reproduce audio ni consulta motores remotos. No se ha compilado ni probado en dispositivo. La imagen en `preview/candytune-home.png` es un mockup estático.

## Alcance solicitado

Música como experiencia principal y vista de video secundaria. Integraciones planificadas por adaptadores:

- Archivos locales (biblioteca del teléfono) y servidor propio compatible.
- Pipe / NewPipe Extractor (YouTube y YouTube Music; módulo opcional y sujeto a cambios del sitio y cumplimiento GPL-3.0).
- PeerTube, Bandcamp, SoundCloud y media.ccc.de según soporte y condiciones de cada plataforma.
- Jamendo y Audius, previa validación de las API, licencias de pistas y condiciones de uso.

Los motores externos no están implementados todavía. No se prometen descargas ni disponibilidad de contenido sin permiso; el reproductor y las fuentes se añadirán luego de validar licencias y APIs.

## Identidad de distribución

No generar APK de prueba. Antes de entregar APK, dejar lista una versión funcional y verificarla. Mantener fijo el `applicationId` y usar una clave de firma de publicación estable y protegida para que futuras versiones puedan actualizar la instalación sin desinstalar. No cambiar identidad ni firma entre builds.

## Build

Requiere Java 17 y Android SDK API 35. `./gradlew assembleDebug`. CI usa GitHub Actions; revisar estado en Actions. Ninguna compilación se considera verificada hasta que el job termine exitosamente.

## Política de builds

La integración continua ejecuta verificaciones y pruebas unitarias; no genera ni publica APK. La primera APK se reservará para cuando haya una versión funcional, comprobada y preparada para actualizar con el mismo identificador y firma estables.
