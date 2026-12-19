# Roadmap

## Fase 0 — Identidad y base
- [x] App Android propia con Kotlin y Compose; CandyTune, La Clave Argentina.
- [x] UI candy maximalista con textura granular brillante por toda la superficie.
- [x] Repo y mockup estático.
- [ ] Build Android reproducible, pruebas y verificación en dispositivo.

## Fase 1 — Música local (implementación inicial en el código)
- [x] Consulta de pistas en Android MediaStore y solicitud de permiso READ_MEDIA_AUDIO/READ_EXTERNAL_STORAGE.
- [x] Lista de pistas locales en Inicio y Biblioteca; selección conectada a Media3 ExoPlayer.
- [ ] Añadir controles completos de cola, progreso, audio focus, Bluetooth, notificación y recuperación.
- [ ] Ejecutar build en CI y probar formatos/flujo en un dispositivo Android real.

## Fase 2 — Integraciones online (módulos separados)
- Pipe/NewPipe Extractor tras revisión GPL-3.0 y verificación de fuente.
- PeerTube API; elección de instancia.
- Bandcamp, SoundCloud y media.ccc.de solo mediante métodos permitidos y con términos revisados.
- Jamendo/Audius con API autorizada y atribución/licencias por pista.

## Fase 3 — Video y servidor personal
- Reproductor de video, subtítulos, orientación.
- Servidor propio compatible configurado por el usuario.

## Distribución y verificación
La CI corre pruebas unitarias, no produce APK. No generar APK hasta que una versión funcional esté compilada y probada. Para la primera APK establecer identidad, `applicationId` y clave estable de firma de publicación; reutilizarla siempre para futuras actualizaciones.
