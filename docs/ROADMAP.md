# Roadmap

## Fase 0 — Identidad y base (en curso)
- [x] Nombre provisional CandyTune y paquete Android propio.
- [x] UI de inicio no minimalista, candy, controles grandes.
- [x] Crear repo nuevo y registrar screenshot mockup.
- [ ] Build reproducible y probar en Android real.

## Fase 1 — Reproductor local
- Permiso de audio solicitado en contexto, indexar MediaStore, búsqueda y carátulas locales.
- Cola, reproducción/pausa, notificación, Bluetooth/foco de audio, persistencia de biblioteca.
- Accesibilidad, tamaños y modo oscuro consistente.

## Fase 2 — Integraciones online (módulos aislados)
- Pipe/NewPipe Extractor (evaluar versión y GPL-3.0, publicar fuentes y avisos requeridos si se distribuye).
- PeerTube REST API; posibilidad de elegir instancias.
- Bandcamp, SoundCloud, media.ccc.de solo si los métodos y términos vigentes permiten el uso previsto.
- Jamendo/Audius tras integrar credenciales autorizadas y respetar atribución/licencias por pista.
- Un contrato común para búsqueda, metadatos, reproducción, carátulas y capacidades. La descarga se habilita solo cuando la fuente y derechos lo permiten.

## Fase 3 — Vista de video y servidor propio
- Reproductor de video, subtítulos y orientación.
- Servidor personal compatible, configurado por la persona usuaria; nunca una lista de fuentes de terceros precargada.

## Criterio de verificación
No marcar adaptador como integrado hasta que compile, tenga prueba de humo con la fuente real, y valide el enlace de reproducción y derechos de la pista. Los motores no funcionan todavía en el prototipo inicial.
