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
- [ ] Compilación y tests CI de la integración NewPipe; resolver incompatibilidades de dependencias/build. Se elevó Kotlin a 2.5.0 para ser compatible con el metadato Kotlin usado por NewPipe Extractor v0.27.1. Pendiente nueva ejecución CI.
- [ ] Ejecutar prueba automatizada de búsqueda de YouTube Music, resolución de stream y buffering Media3 en emulador Android (primer intento no inició porque el runner no ofreció aceleración KVM; el flujo ahora sube la APK de debug antes de intentar emulador, así un fallo de arranque no borra el artefacto de prueba; KVM se configura según guía del runner).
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

- [ ] DNS HTTPS Cloudflare agregado como respaldo cuando falla el DNS del dispositivo. Pendiente: compilar, probar en emulador/teléfono y comprobar búsqueda/reproducción real; no afirmar resuelto hasta eso.

- [ ] Recuperación DNS para búsquedas, extracción NewPipe y stream Media3: resolver del sistema primero; Cloudflare DNS-over-HTTPS solo como fallback si el sistema devuelve UnknownHost. No validado aún en Android real; además requiere conectividad HTTPS a Cloudflare. La app debe informar esta consulta de DNS externa.
- [ ] Se mantiene NewPipe Extractor v0.27.1; la actualización a v0.27.2 se descartó porque usa metadatos Kotlin incompatibles con el compilador actual. El client ID de SoundCloud y la búsqueda requieren validación tras el cambio de DNS.
