# Roadmap

## Prioridad
- Principal: catálogo online, recomendaciones/tendencias y búsqueda por fuente o con resultados combinados.
- Secundaria: biblioteca y reproducción de audio local.
- Video, función separada y secundaria.
- Internet Archive excluido por pedido explícito.

## Motores e integración
- [x] Adaptadores existentes: Audius (API oficial), media.ccc.de (grabaciones de audio con licencia declarada y atribución), PeerTube (instancias públicas, filtro de licencia/audio según adaptador actual).
- [x] Añadida integración NewPipe Extractor v0.27.1 GPL-3.0-or-later como motor seleccionable para YouTube Music, YouTube, SoundCloud y Bandcamp.
- [x] Resolución del enlace seleccionado a una URL directa de audio/HLS/DASH antes de entregarla al reproductor Media3.
- [ ] Compilación y tests CI de la integración NewPipe; resolver incompatibilidades de dependencias/build. Dos ejecuciones iniciales fallaron por nulabilidad Kotlin (la segunda ya no tenía el error de desugaring); se ajustó ahora el acceso nullable al URL del stream. Pendiente nueva ejecución CI.
- [ ] Ejecutar prueba automatizada de búsqueda de YouTube Music, resolución de stream y buffering Media3 en emulador Android (primer intento no inició porque el runner no ofreció aceleración KVM; se detectó que la acción deshabilitaba aceleración; se configura permiso KVM como recomienda el runner antes de reintentar).
- [ ] Prueba end-to-end de búsqueda/stream por motor en el teléfono Android real de Daniel (no reemplazada por emulador).
- [ ] Resolver audio por cada item de la cola; el avance actual de NewPipe reproduce en cola de una sola pista mientras se construye la resolución por transición.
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
