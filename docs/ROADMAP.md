# Roadmap

## Fase 0 — Identidad y base
- [x] App Android propia con Kotlin y Compose; CandyTune, La Clave Argentina.
- [x] UI de inicio colorida y maximalista, textura granulada/brillante por toda la superficie, botones con relieve.
- [x] Repo y mockup visual estático.
- [ ] Build reproducible y prueba en Android real.

## Fase 1 — Reproductor local
- Permiso de audio solicitado en contexto, indexar MediaStore, búsqueda y carátulas locales.
- Cola, reproducción, notificación, Bluetooth/foco de audio y persistencia de biblioteca.
- Accesibilidad, tamaños y modo oscuro coherente.

## Fase 2 — Integraciones online (módulos aislados)
- Pipe/NewPipe Extractor (evaluar versión y GPL-3.0, publicar fuentes y avisos requeridos si se distribuye).
- PeerTube REST API; elección de instancias.
- Bandcamp, SoundCloud, media.ccc.de solo con métodos y términos vigentes que permitan el uso previsto.
- Jamendo/Audius tras integrar APIs autorizadas y respetar atribución/licencias por pista.
- Contrato común para búsqueda, metadatos, reproducción, carátulas y capacidades. Descargas solo si fuente y derechos lo permiten.

## Fase 3 — Vista de video y servidor propio
- Reproductor de video, subtítulos y orientación.
- Servidor personal compatible, configurado por la usuaria.

## Distribución y verificación
No generar APK hasta que haya funciones reales andando y pruebas funcionales. Antes de la primera APK, fijar nombre/identidad, `applicationId`, clave de firma de publicación persistente y configuración de actualizaciones; nunca cambiar la firma para nuevas versiones. No prometer conexión real hasta validar la fuente y los derechos.
