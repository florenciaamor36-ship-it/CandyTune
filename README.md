# CandyTune

App Android de música y video de **La Clave Argentina**, con identidad propia, textura candy azucarada y brillante por toda la interfaz, colores intensos y controles con volumen visual. La inspiración visual es un lenguaje general de juego candy; no se reutilizan logos, personajes, interfaz ni recursos de Pixar o Candy Crush Saga.

## Estado real

En el código ya existe una primera ruta de **biblioteca de audio local**: consulta metadatos públicos de Android MediaStore, muestra canciones, solicita permiso de audio en tiempo de ejecución y conecta la reproducción con AndroidX Media3 ExoPlayer. La app permite elegir y reproducir una pista local cuando los archivos compatibles están presentes en un dispositivo.

Aún no hay build exitosa ni prueba en un teléfono. No se generaron APK. La disponibilidad/decodificación concreta de cada formato y el comportamiento en dispositivo deben probarse en Android real antes de considerar esta función lista. La UI contiene secciones de búsqueda y video que por ahora informan que esos motores se implementarán después.

La imagen en `preview/candytune-home.png` es un mockup estático, no captura del programa corriendo.

## Próximas integraciones (módulos aislados)

- Servidor propio compatible.
- Pipe/NewPipe Extractor (YouTube/YouTube Music; opcional, sujeto a cambios de sitio y a cumplir GPL-3.0).
- PeerTube, Bandcamp, SoundCloud, media.ccc.de, Jamendo y Audius, cada uno sujeto a disponibilidad de API, permisos y licencias de pista.

No se prometen descargas ni acceso a contenido sin permiso; no asumir que las integraciones están hechas hasta validarlas con fuente real.

## Identidad de distribución

No generar APK de prueba. Cuando haya una versión funcional y comprobada, preparar la primera APK con identidad de distribución definitiva, conservar fijo `applicationId` y utilizar una clave de firma estable y protegida para permitir actualizaciones sin desinstalar.

## Build y validación

Requiere JDK 17 y Android SDK API 35. `./gradlew testDebugUnitTest` ejecuta las pruebas de unidad. El workflow CI no genera ni publica APK. La compilación/ejecución de app se verificará en un pipeline Android y dispositivo antes de entregar una build.
