# CandyTune

App Android de **La Clave Argentina**. Prioridad acordada: **música online primero**, biblioteca del teléfono secundaria y videos en una sección aparte.

## Estado del código
- Internet Archive Netlabels: filtra ítems de audio con licencia CC declarada (BY/BY-SA/CC0) revalidada en metadata; reproduce MP3 en streaming.
- Audius: adaptador contra la API oficial, carga trending al inicio y permite buscar; usa solo pistas que la API marca disponibles y streamables, llama al endpoint oficial de stream y respeta paginación.
- media.ccc.de: búsqueda de eventos/grabaciones; solo añade grabaciones de audio si existe URL HTTPS y la descripción declara una licencia CC BY/BY-SA/CC0 permitida, preservando enlace a la charla.
- PeerTube: búsqueda federada en instancias públicas, reconsulta detalles por instancia, añade solo archivos separados audio-only y licencias CC BY/BY-SA/CC0; no incluye videos ni licencias restrictivas.
- Inicio carga música online y permite búsqueda por texto/géneros; Buscar combina resultados de los cuatro motores con etiqueta de fuente y carga más resultados. La biblioteca del teléfono se mantiene como alternativa separada.
- Verificación externa: IA devolvió resultados/licencia CC y MP3 `206 audio/mpeg`; Audius devolvió pistas y stream `206 audio/mpeg`; media.ccc.de devolvió búsqueda y audio grabado `206`. Las pruebas de endpoint no demuestran reproducción end-to-end desde CandyTune en Android.
- La versión de cuatro fuentes está en integración; compilar y probar las búsquedas en CI antes de considerarla validada. Sigue pendiente probar reproducción end-to-end desde la app en un Android real. No generar APK de prueba.

Internet Archive y media.ccc.de declaran licencias en sus metadatos/descripciones; no es una auditoría independiente de derechos. Pipe/NewPipe, Bandcamp, SoundCloud y Jamendo siguen pendientes; requieren adaptadores separados y revisión de APIs, términos y atribución/licencias. El adaptador PeerTube también debe verificarse en CI y en dispositivo. Servidor personal también pendiente.

## Distribución
No crear APK hasta tener funciones andando y verificadas en dispositivo. `applicationId` estable: `com.laclave.candytune`; antes de la primera APK preparar firma de publicación permanente y protegida, y conservarla para las actualizaciones.
