# Roadmap

## Prioridad
- Principal: catálogo online, recomendaciones/tendencias y búsqueda por fuente o con resultados combinados.
- Secundaria: biblioteca y reproducción de audio local.
- Video, función separada y secundaria.
- Internet Archive excluido por pedido explícito.

## Motores e integración
- [x] Adaptadores heredados existen en el código, pero tras pedido de Daniel solo se habilitan/consultan SoundCloud, YouTube, YouTube Music y PeerTube. Audius, media.ccc.de y Bandcamp no se ofrecen como motores activos.
- [x] NewPipe Extractor v0.27.1 GPL-3.0-or-later usado para YouTube Music, YouTube y SoundCloud; Bandcamp permanece excluido de la configuración activa.
- [x] Resolución del enlace seleccionado a una URL directa de audio/HLS/DASH antes de entregarla al reproductor Media3.
- [x] Compilación y tests unitarios CI para la rama con recuperación DNS y NewPipe; emulador pasó prueba Audius búsqueda+buffer Media3 (2026-12-19).
- [x] CI emulador: Audius encontró resultados y Media3 llegó a READY. YouTube Music devolvió resultados pero Google bloqueó resolución desde IP anónima CI; esa prueba queda omitida por bloqueo externo, no validada.
- [ ] Prueba end-to-end de búsqueda/stream por motor en el teléfono Android real de Daniel (no reemplazada por emulador).
- [ ] Cola NewPipe: se intentan resolver hasta 8 temas del mismo motor y se omiten los que fallen antes de crear la cola. Falta verificar transición y reproducción de varias pistas en Android físico.
- [ ] Sesión de medios/servicio en segundo plano, notificación y controles del sistema.
- [ ] Tendencias y sugerencias con fuente/fecha de actualización claramente visibles.
- [ ] Confirmar términos y permisos de cada proveedor; no afirmar que licencia reportada por una plataforma verifica derechos de autor.
- [ ] Jamendo solo con API oficial y client ID de desarrollador; no disponible aún.
- [ ] Integrar un servidor musical propio si Daniel facilita endpoint seguro.

## GPL y distribución
- [x] CandyTune adopta GPL-3.0-or-later tras autorización de Daniel para cumplir GPL de NewPipe.
- [x] Incluir texto `LICENSE` y créditos iniciales en `THIRD_PARTY_NOTICES.md`.
- [ ] Publicar/ofrecer código fuente correspondiente al entregar cualquier binario y completar avisos de todas las dependencias transitivas.
- [ ] Revisión jurídica/técnica de la distribución GPL; no generar release hasta la verificación real y preparación de firma estable.

## Requisito de validación
- CI verde acredita compilación y tests en CI, no funcionamiento real de la aplicación. Antes de llamar una APK “funcional”, validar instalación limpia y búsqueda/reproducción de varias fuentes en Android físico, fallos de red comprensibles, audio local, cola, controles y comportamiento de segundo plano. No hay APK final/distribución hasta entonces.

- [ ] DNS HTTPS Cloudflare agregado como respaldo cuando falla el DNS del dispositivo. Pendiente: compilar, probar en emulador/teléfono y comprobar búsqueda/reproducción real; no afirmar resuelto hasta eso.

- [ ] Recuperación DNS del sistema con respaldo Cloudflare DNS-over-HTTPS implementada para búsquedas, NewPipe y streams Media3. Tests unitarios cubren prioridad/fallback; falta validar en teléfono real con el DNS que falla. Usa Cloudflare solo al recibir UnknownHost del resolver del sistema.
- [ ] Se mantiene NewPipe Extractor v0.27.1; la actualización a v0.27.2 se descartó porque usa metadatos Kotlin incompatibles con el compilador actual. El client ID de SoundCloud y la búsqueda requieren validación tras el cambio de DNS.

## Búsqueda profesional por tipo (2026-12-19)
- [x] Selector visible de Canción, Artista, Álbum, Video y Playlist; no mostrar en todos los motores tipos que la fuente no soporta.
- [x] En resultados combinados deduplicar por tipo+título+artista, puntuar coincidencia exacta/frase/tokens, descartar resultados sin coincidencia con la consulta y ordenar por relevancia.
- [x] Tarjetas tipadas; artistas/álbumes/videos/playlists abren el resultado original en vez de mandarlos al reproductor de audio.
- [ ] Probar cada filtro con consultas reales en Android físico; YouTube Music/YouTube pueden exigir CAPTCHA/verificación para IPs anónimas.
- [ ] Revisar que filtros devuelvan la taxonomía correcta de NewPipe para cada sitio (actual inicial: YouTube Music artistas/álbumes; YouTube videos/canales/listas).
- [ ] Confirmar flujo del reproductor en el teléfono: audio audible, cola, pistas NewPipe siguientes, controles y red variable. CI verificó Audius hasta Media3 READY, no audio en parlantes ni validación de todo el reproductor.


## Portada visual tipo streaming (2026-12-19)
- [x] La portada dejó el banner único/listado vertical: cabecera con saludo, búsqueda inmediata, secciones y carruseles de tarjetas cuadradas para online/local, más accesos por género.
- [x] Mantiene la identidad CandyTune: degradados saturados, azúcar/brillo, relieve, sombras y controles de reproducción visibles en tarjetas.
- [ ] Revisar la vista en el teléfono Android de Daniel; la captura de CI debe comprobar densidad/tamaño y desplazamiento en pantalla real.
- [ ] Portada necesita datos de tendencias y portadas reales por motor (todavía no hay API para rellenar álbum art fiable ni recomendaciones personalizadas).


## Motores por solicitud de Daniel (2026-12-19)
- [x] Motores permitidos en selector y consultas reducidos a SoundCloud, YouTube, YouTube Music y PeerTube. Audius, media.ccc.de y Bandcamp no se invocan ni se muestran.
- [x] Búsqueda por tipo canción/artista/álbum/video/playlist mantiene solo fuentes compatibles.
- [x] Resultados agrupados bajo una sección por motor con conteo/estado vacío, incluso al buscar en todos.
- [ ] Las funciones de pista exactas dependen de los extractores de terceros; validar por motor en teléfono. SoundCloud/YouTube pueden bloquear o cambiar respuestas.
- [x] Spotube revisado como referencia open source de navegación musical; CandyTune adopta patrones genéricos y conserva marca/skin propia, no reutiliza assets/código/UI literal. Spotube está en Flutter y usa plugins; CandyTune sigue Compose nativo Android.


## Experiencia de app musical profesional (2026-12-19)
- [x] Buscar: rediseño de descubrimiento con tipos, motor, filtros funcionales por duración, menú de orden, resultados separados por fuente, estados vacíos y más resultados.
- [x] Biblioteca: buscador local por título/artista, filtro de duración, orden alfabético y estado de permiso/vacío.
- [x] Videos conduce a búsqueda de tipo Video en motores compatibles.
- [x] Ajustes muestran fuentes activas, exclusiones, privacidad DNS y créditos; se quitaron avisos decorativos sin acción.
- [ ] No existe un catálogo de tendencias, favoritos persistentes, ecualizador, cola editable, portadas reales ni preferencias guardadas; no presentarlos como funciones completadas.
- [ ] Validación final de pantallas, filtros y reproducción en teléfono físico pendiente.
- [x] Inspiración visual general de apps de música, skin propia candy profesional; no se copia íntegramente una UI protegida ni assets de terceros.


## Continuación: experiencia musical premium/candy (2026-12-19)
- [x] Favoritos persistidos localmente con metadatos, guardado desde tarjetas, resultados y reproductor; pestaña en biblioteca para alternar todo/favoritos.
- [x] Portada y reproductor muestran arte real provisto por la fuente cuando está disponible, con placeholder candy si falta.
- [x] Reproductor expandido ocupa la pantalla completa, conserva minimizado y navegación inferior mientras no está abierto.
- [ ] Verificar persistencia de favoritos tras cierre/relanzamiento, navegación, player expand/collapse y portadas en Android físico.
- [ ] Faltan cola editable, reproducción aleatoria/repetir, favoritos online con fuente estable y opciones de preferencias persistidas; no decir que están completas.
