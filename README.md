# CandyTune

App Android de **La Clave Argentina**. Prioridad acordada: **música online primero**, biblioteca del teléfono secundaria y videos en una sección aparte.

## Estado del código
- Internet Archive Netlabels: filtra ítems de audio con licencia CC declarada (BY/BY-SA/CC0) revalidada en metadata; reproduce MP3 en streaming.
- Audius: adaptador contra la API oficial, carga trending al inicio y permite buscar; usa solo pistas que la API marca disponibles y streamables, llama al endpoint oficial de stream y respeta paginación.
- Inicio carga música online y permite búsqueda por texto/géneros; Buscar reúne resultados de ambos motores con etiqueta de fuente y carga más resultados. La biblioteca del teléfono se mantiene como alternativa separada.
- Verificación externa de ambos servicios: IA devolvió resultados/licencia CC y un MP3 contestó `206 audio/mpeg`; Audius devolvió resultados oficiales y el stream de una pista contestó `206 audio/mpeg`. Esas pruebas de endpoint no demuestran todavía reproducción desde la app en un Android.
- La versión online aún debe compilarse con CI y probarse en un teléfono Android real. No marcarla como funcional hasta verificar reproducción desde la app. No generar APK de prueba.

Internet Archive declara licencias a nivel de registro: esto no es una auditoría independiente de derechos. Los motores PeerTube, Pipe/NewPipe, Bandcamp, SoundCloud, media.ccc.de, Jamendo y Audius aún no están integrados; todos requieren adaptadores separados y revisión de APIs, términos y atribución/licencias. Servidor personal también pendiente.

## Distribución
No crear APK hasta tener funciones andando y verificadas en dispositivo. `applicationId` estable: `com.laclave.candytune`; antes de la primera APK preparar firma de publicación permanente y protegida, y conservarla para las actualizaciones.
