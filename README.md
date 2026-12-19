# CandyTune

Aplicación Android de **La Clave Argentina**. Prioridad: música online; biblioteca local secundaria; video como sección separada. Internet Archive no está incluido.

## Motores

El selector contempla `Todos` y fuentes individuales. Los adaptadores API existentes son Audius, PeerTube y media.ccc.de. NewPipe Extractor v0.27.1 agrega búsqueda y resolución de streams para YouTube/YouTube Music, SoundCloud y Bandcamp; también declara soporte para PeerTube y media.ccc.de. Los resultados que comparten fuente pueden venir por el adaptador API original o por NewPipe. Las fuentes externas pueden cambiar o bloquear peticiones; las búsquedas no garantizan derechos de uso ni disponibilidad permanente.

La extracción de un enlace para intentar reproducirlo **no demuestra** que Media3 reproduzca cada combinación de formato/servicio o que funcione en todos los teléfonos. Verificar búsqueda, errores, atribución, audio en primer plano, cola y reproducción real en dispositivo sigue siendo obligatorio.

## Desarrollo y verificación

`./gradlew testDebugUnitTest assembleDebug` ejecuta tests y crea un APK debug de prueba. Un build o test verde no equivale a una validación end-to-end en un teléfono Android. No hay APK de distribución en este repo. Antes de distribución: probar dispositivos reales, resolver audio en cola/segundo plano/controles multimedia, publicar código fuente correspondiente y revisar todas las licencias y avisos de dependencias; definir identidad/firma estable.

## Licencias

El proyecto y la obra combinada se licencian bajo GPL-3.0-or-later por incluir NewPipe Extractor. Ver `LICENSE` y `THIRD_PARTY_NOTICES.md`. La distribución de binarios requiere cumplir la licencia completa, incluida la entrega/oferta de código fuente correspondiente y avisos. Las dependencias transitivas también necesitan un inventario de licencias antes de distribución pública.


Si el DNS del teléfono falla, CandyTune intenta una resolución de respaldo por DNS sobre HTTPS con Cloudflare solo para los nombres que fallan; esto comunica esos nombres de host a Cloudflare. El resto de tráfico sigue con HTTPS normal. La búsqueda online necesita conexión a Internet y los sitios pueden cambiar o bloquear sus extractores.


## Búsqueda tipada
La búsqueda separa canciones, artistas, álbumes, videos y playlists, y oculta los tipos no compatibles con el motor seleccionado. “Todos” deduplica y ordena coincidencias por relevancia de título/artista; no conserva resultados sin coincidencia con todos los términos de la consulta. Los elementos que son metadatos (artista/álbum/video/playlist) abren su página de origen; no se presentan como pistas reproducibles.


## Inicio visual
Inicio usa un formato de descubrimiento de música con búsqueda arriba, secciones horizontales de tarjetas de reproducción y accesos rápidos por género, conservando la textura brillante de CandyTune. Las recomendaciones se muestran solo a partir de resultados existentes; no se inventan tendencias.


## Motores de búsqueda
Motores online visibles y consultados: SoundCloud, YouTube, YouTube Music y PeerTube. Audius, media.ccc.de y Bandcamp no se invocan ni se muestran. La búsqueda permite canción, artista, álbum, video o playlist cuando el motor soporta ese tipo, y agrupa resultados por motor.


## Interfaz profesional en progreso
La búsqueda incorpora filtros operativos y secciones por motor; la biblioteca permite buscar y filtrar el catálogo local. Las preferencias muestran fuentes activas y datos de privacidad. Funciones como tendencias, favoritos persistentes y cola editable permanecen pendientes.


## Colección y reproductor
Los favoritos se guardan localmente en el dispositivo y aparecen en la pestaña de biblioteca. Las portadas llegan desde los proveedores cuando están disponibles; si no, CandyTune usa arte de reserva propio. La validación del estado persistido y la experiencia del reproductor en teléfono físico sigue pendiente.
