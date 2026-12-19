# Roadmap

## Prioridad acordada
- Principal: música online y búsqueda por fuentes online.
- Secundaria: biblioteca y reproducción de archivos del teléfono.
- Video como sección secundaria.

## Fase 0 — Identidad
- [x] App Android: CandyTune, La Clave Argentina.
- [x] Repo separado. Estética candy en evolución; la maqueta no se considera aprobada.

## Fase 1 — Música online primero
- [x] Adapter Netlabels de Internet Archive con licencia CC declarada revalidada en metadata y filtro MP3.
- [x] Adapter Audius vía API oficial: trending/búsqueda, filtro `is_streamable`/`is_available`, stream oficial y paginación.
- [x] Adapter media.ccc.de vía API pública de búsqueda: solo grabaciones de audio con URL HTTPS y CC BY/BY-SA/CC0 declarada en la descripción; guarda atribución a charla/fuente.
- [x] Adapter PeerTube inicial: busca en instancias públicas; obtiene detalles de cada video y filtra archivos audio-only con licencias CC BY/BY-SA/CC0.
- [x] Verificación externa de PeerTube: búsqueda federada encontró una pista CC BY; detalle confirmó archivo solo de audio y URL HTTPS que respondió HTTP 206 `video/mp4` (contenedor de audio-only).
- [ ] Compilar estado de cuatro fuentes con CI y probar reproducción en Android real.
- [x] UI fusiona resultados online; conserva fuente y licencia declarada cuando está disponible.
- [x] Verificación externa de endpoints: IA MP3 `206 audio/mpeg`; Audius stream `206 audio/mpeg`; media.ccc.de respondió búsqueda de eventos y grabación `206`.
- [x] Compilar el estado de tres fuentes y ejecutar pruebas unitarias en CI (run 50441869287, commit 0d4ea32398d94c7815020f7bf78a746782e1d9b9; no genera APK).
- [ ] Probar búsqueda/reproducción end-to-end en teléfono Android real.
- [ ] Seguir integrando fuentes online; verificar API, términos/licencias y estabilidad de cada adaptador.
- [ ] Audio focus, servicio/controles del sistema y sesión de medios.

## Fase 2 — Más servicios online, aislados
- Pipe/NewPipe Extractor tras revisión GPL-3.0, publicación de código/avisos y compatibilidad cambiante.
- PeerTube API, selector de instancias y videos.
- Bandcamp, SoundCloud, media.ccc.de si las condiciones y métodos de acceso lo permiten.
- Jamendo con API oficial; requiere client ID y debe filtrar por `audio`/licencia y respetar `audiodownload_allowed` (no descargar por defecto).
- Audius API y streaming ya añadidos en código; validar distribución, atribución, streaming end-to-end y estabilidad.
- Servidor musical propio.

## Fase 3 — Audio local secundario y video
- [x] MediaStore local y ExoPlayer, selector de Biblioteca.
- [ ] Video, orientación y subtítulos.
- [ ] Pruebas en dispositivos de audio local/streaming.

## Entrega
No producir APK hasta versión funcional y comprobada en Android real. Mantener el `applicationId` fijo y una firma protegida y estable antes de la primera APK; futuras actualizaciones usarán la misma firma.
