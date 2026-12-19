# CandyTune

App Android de **La Clave Argentina**. Prioridad acordada: **música online primero**, biblioteca del teléfono secundaria y videos en una sección aparte.

## Estado del código
- Un adapter inicial consulta Internet Archive Netlabels, filtra ítems de audio con declaración de licencia CC BY/CC BY-SA/CC0 y revalida la metadata. Se muestran resultados con fuente/licencia y ExoPlayer reproduce el MP3 remoto por streaming.
- Inicio carga música online y contiene búsqueda por texto y chips de género; la pestaña Buscar tiene resultados. La biblioteca del teléfono se mantiene como alternativa separada.
- Se consultó la API real y se verificó un MP3 de muestra: solicitud HTTP Range devolvió `206 audio/mpeg`. Esta verificación fue externa, todavía no prueba el flujo end-to-end dentro de CandyTune.
- La versión online aún debe compilarse con CI y probarse en un teléfono Android real. No marcarla como funcional hasta verificar reproducción desde la app. No generar APK de prueba.

Internet Archive declara licencias a nivel de registro: esto no es una auditoría independiente de derechos. Los motores PeerTube, Pipe/NewPipe, Bandcamp, SoundCloud, media.ccc.de, Jamendo y Audius aún no están integrados; todos requieren adaptadores separados y revisión de APIs, términos y atribución/licencias. Servidor personal también pendiente.

## Distribución
No crear APK hasta tener funciones andando y verificadas en dispositivo. `applicationId` estable: `com.laclave.candytune`; antes de la primera APK preparar firma de publicación permanente y protegida, y conservarla para las actualizaciones.
