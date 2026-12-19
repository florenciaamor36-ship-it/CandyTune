# Roadmap

## Prioridad acordada
- Principal: música online y búsqueda por fuentes online.
- Secundaria: biblioteca y reproducción de archivos del teléfono.
- Video como sección secundaria.

## Fase 0 — Identidad
- [x] App Android: CandyTune, La Clave Argentina.
- [x] Repo separado. Estética candy en evolución; la maqueta no se considera aprobada.

## Fase 1 — Música online primero
- [x] Adapter inicial: catálogo Netlabels de Internet Archive Advanced Search, con licencia CC declarada revalidada en metadata y filtro MP3.
- [x] Resultado online con fuente/licencia y reproducción HTTP/MP3 por ExoPlayer; catálogo autoload y búsqueda por texto/géneros.
- [x] Verificación externa de API: búsqueda devolvió resultados. Archivo de muestra respondió HTTP 206 `audio/mpeg`; esto no sustituye prueba desde la app.
- [ ] Compilar la versión actual y validar búsqueda/reproducción online en teléfono Android real.
- [ ] Navegación/paginación, permisos/rate-limits y catálogo atractivo sin depender de una sola fuente.
- [ ] Audio focus, servicio/controles del sistema y sesión de medios.

## Fase 2 — Más servicios online, aislados
- Pipe/NewPipe Extractor tras revisión GPL-3.0, publicación de código/avisos y compatibilidad cambiante.
- PeerTube API, selector de instancias y videos.
- Bandcamp, SoundCloud, media.ccc.de si las condiciones y métodos de acceso lo permiten.
- Jamendo/Audius con API autorizada, atribución y licencias por pista.
- Servidor musical propio.

## Fase 3 — Audio local secundario y video
- [x] MediaStore local y ExoPlayer, selector de Biblioteca.
- [ ] Video, orientación y subtítulos.
- [ ] Pruebas en dispositivos de audio local/streaming.

## Entrega
No producir APK hasta versión funcional y comprobada en Android real. Mantener el `applicationId` fijo y una firma protegida y estable antes de la primera APK; futuras actualizaciones usarán la misma firma.
