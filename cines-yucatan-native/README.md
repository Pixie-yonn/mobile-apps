# Cines Yucatán - App Nativa Android (v1 Mérida)

Aplicación nativa Android en Kotlin con Jetpack Compose para encontrar cines en Mérida, Yucatán, ver su ubicación en un mapa, su cartelera y sus ofertas.

## v1.6.1 (2026-12-05)
- Corrección de la v1.6: faltaba el import de AndroidView (la compilación fallaba) y el mapa estaba dentro de un scroll vertical que le robaba el gesto de moverlo arriba/abajo. Ahora el mapa queda fijo arriba con todos sus gestos y solo la lista de cines hace scroll abajo.

## v2.6.1 (2026-12-06)
- Arreglo del build: las corridas #19 (v2.5) y #20 (v2.6) fallaban porque la dependencia de ML Kit estaba mal escrita como `text-recognition-latin`, que no existe. La correcta para reconocer texto en latín es `com.google.mlkit:text-recognition:16.0.0` (verificado en Maven Central y en la documentación de ML Kit). Sin cambios visibles.

## v2.6 (2026-12-06)
- **Mis películas ahora es una colección por género:** al agregar una película desde Escanear póster, TMDB trae también su sinopsis, año, géneros y un dato interesante (la frase oficial de la película, o su calificación en TMDB si no tiene). Esos datos solo se ven al tocar la película (en su detalle), no en la tarjeta. La lista se organiza en secciones por género (Acción, Comedia, Terror…) dentro de Pendientes y de Ya las vi, y cada tarjeta muestra sus géneros. Las películas agregadas a mano (sin TMDB) simplemente no tienen esos datos.

## v2.5 (2026-12-06)
- **Escanear póster (nuevo botón en Mis películas):** abre la cámara en vivo; ML Kit lee el texto del póster y muestra las líneas detectadas. Tocas el texto que sea el título y la app busca su póster oficial en TMDB para que elijas cuál usar. También se puede escribir el título a mano y buscarlo. La película se guarda en Pendientes con su póster oficial. Requiere internet y la llave gratuita de TMDB (va dentro de la app). La foto manual sigue disponible como respaldo.

## v2.4 (2026-12-06)
- **Mis películas (nueva pestaña):** diario personal de cine. "Agregar película" con nombre, cine (opcional) y foto del póster: "Tomar foto" con la cámara o "De galería". Las películas quedan en "Pendientes"; al tocar una se abre su detalle para marcarla "Ya la vi", ponerle de 1 a 5 estrellas y escribir cómo estuvo. La lista muestra "Pendientes" y "Ya las vi" por separado, y todo se guarda en el teléfono (movies.json y las fotos en filesDir/posters/), así que no se pierde al cerrar la app. Las fotos se guardan reducidas al mostrarlas para no gastar memoria.

## v2.3.1 (2026-12-06)
- **Arreglo del scroll de la lista:** en la pestaña Cines (y en Ofertas) la lista crecía más que la pantalla, así que los últimos cines quedaban abajo fuera de alcance y el scroll no dejaba bajar hasta ellos. Ahora la pestaña ocupa solo el espacio que queda bajo el encabezado y la lista hace scroll hasta el último cine. De paso, el botón "Actualizar ubicación" ya no se corta y se lee completo.

## v2.3 (2026-12-06)
- **Ofertas de hoy:** la pestaña Ofertas ahora pone arriba lo que aplica hoy según el día de la semana, con distintivo HOY (los 2x1 y combos de lunes, martes y jueves salen primero en su día; las ofertas vigentes siempre también aparecen arriba). El resto de la semana queda abajo en "Otras ofertas de la semana".
- **Cines favoritos:** cada tarjeta de cine tiene una estrella ☆/★ para guardarlo; el detalle también tiene el botón "Guardar en favoritos". Los favoritos se guardan en el teléfono (no se pierden al cerrar la app) y el chip "★ Favoritos" filtra la lista para ver solo los tuyos.

## v2.2 (2026-12-06)
- "Ver cartelera y comprar boletos" ahora abre la cartelera ya con ese cine seleccionado: Cinépolis usa el enlace cinepolis.com/mx?cinema=<slug> (verificado en el navegador: preselecciona el cine y muestra su chip; la ruta vieja /cartelera/merida/<slug> NO lo hace y lleva a la cartelera general). Slugs verificados con el navegador: Sendero y Plaza Las Américas; los demás siguen el mismo patrón (Kukulcán visto en el propio enlace de Cinépolis). Cinemex Itzaes ahora tiene su URL directa https://cinemex.com/cine/397/itzaes (verificada). Rex sigue con la cartelera general de Cinemex porque Rex ya no aparece en la lista de cines de Mérida de cinemex.com. Ojo: si en la página de Cinépolis ya habías guardado otro cine antes, la página conserva ese y no el del enlace; hay que quitarlo con la X del chip "Cines" y volver a abrir desde la app.

## v2.1 (2026-12-06)
- Filtro por formato en la pestaña Cines: chips Todos, VIP, Platino, 3D y 4DX, que se combinan con el filtro de cadena, el buscador y Cerca de mí. Cada tarjeta muestra sus formatos y el detalle del cine también. Formatos verificados en la web oficial de cada cadena: VIP en Altabrisa y The Harbor, Platino en Galerías, 4DX solo en Las Américas, 3D en Altabrisa, Las Américas, Sendero, La Isla, The Harbor, Akrópolis, Caucel, Galerías y Macroplaza. Sin IMAX: en Mérida no hay sala IMAX actualmente según el listado de salas IMAX en México. Los cines sin formato verificado (Kukulcán, Canek, Itzaes, Uptown, Rex, Siglo XXI) solo aparecen en Todos.

## v2.0.1 (2026-12-06)
- Corrección de compilación de la v2.0: faltaba el import de Alignment, por lo que la corrida habría fallado. Sin cambios visibles.

## v2.0 (2026-12-06)
- La lista de la pestaña Mapa seguía en un hueco muy chico y no se podía bajar bien: ahora el mapa se puede ocultar con el botón 'Ocultar mapa' junto a 'Cines en Mérida' y la lista ocupa casi toda la pantalla (con 'Ver mapa' vuelve). Cerca de mí: si el permiso quedó denegado, ahora aparece el botón 'Abrir Ajustes' que lleva directo a los permisos de la app, el mensaje explica dónde activarlo, y el tiempo de espera del GPS subió de 10 a 15 segundos.

## v1.9 (2026-12-06)
- Arreglo de Cerca de mí: antes, si no había última ubicación guardada y el GPS no daba señal, la app se quedaba en 'Buscando tu ubicación…' para siempre y no salía nada. Ahora hay tiempo límite de 10 segundos y si el GPS está apagado lo dice de inmediato. En la pestaña Mapa el mapa bajó de 380 a 300 dp para que la lista tenga más espacio, y el botón 'Ver cartelera' ahora es 'Ver lista' y te lleva a la pestaña Cines, donde la lista ocupa toda la pantalla.

## v1.8 (2026-12-06)
- Cines cerca de mí: botón en la pestaña Cines que pide permiso de ubicación (GPS), obtiene tu posición con LocationManager y ordena los cines del más cercano al más lejano, mostrando la distancia en km en cada tarjeta y en el detalle del cine. Botón Actualizar ubicación para refrescarla. En el mapa sale un punto azul con 'Estoy aquí'. Sin permiso o sin GPS, la app lo dice y sigue funcionando normal.

## v1.7 (2026-12-05)
- Pines con logo: ya no son el pin verde de osmdroid. Cada pin se dibuja en la app con el color y la letra de su cadena: Cinépolis azul oscuro #003152 con C blanca, Cinemex rojo #E30613 con X blanca, Siglo XXI verde oscuro con XXI blanca. Se ven sin internet y al tocarlos abren el detalle del cine.

## v1.6 (2026-12-05)
- Mapa con osmdroid 6.1.20 (gratis, sin llave ni pago): MapView nativo con mosaicos OpenStreetMap (MAPNIK), centro Mérida 20.97, -89.62 zoom 12, multitouch, 15 marcadores con título y tap que abre el detalle del cine. User-Agent propio CinesYucatan/1.6 para cumplir la política de mosaicos de OSM. Reemplaza el Canvas nativo de la v1.5.

## v1.5 (2026-12-05)
- Mapa nativo: después de 4 intentos el WebView/Leaflet nunca llegó a ejecutar JavaScript en el teléfono (caja gris sin mensaje de error ni controles de Leaflet, o sea el script ni arrancaba). Se eliminó el WebView por completo. El mapa ahora es un Canvas nativo de Compose: fondo claro con calles, 15 pines de color por cadena con nombre, tocar un pin abre el detalle del cine, leyenda Cinépolis/Cinemex/Otros. No depende de internet, JavaScript ni mosaicos. Para calles reales y cómo llegar sigue el botón Google Maps. map.html queda en assets sin usarse.

## v1.4 (2026-12-05)
- Códigos del mapa revisados y aplicados (aportados por el usuario): MapTab con logs en Logcat (onConsoleMessage/onReceivedError), clip en esquinas redondeadas; map.html con initMap() en DOMContentLoaded, onerror con línea, validación lat/lon, y los 15 cines completos. Correcciones aplicadas en revisión: window.map = map para que el invalidateSize() de Kotlin funcione, y chequeo de document.readyState para que initMap corra aunque el script cargue tarde.

## v1.3 (2026-12-05)
- Mapa a fondo: la causa era que Android bloquea que una página file:// cargue otros archivos file:// (leaflet.js/css), por eso Leaflet nunca arrancaba y el mapa quedaba gris. Ahora Leaflet va incrustado dentro de map.html (un solo archivo, sin archivos externos), con allowFileAccessFromFileURLs activado y onPageFinished que revalida el tamaño. Solo las calles (CARTO) dependen de internet.

## v1.2 (2026-12-05)
- Mapa con Leaflet guardado dentro de la app (sin depender del CDN en cada carga), mosaicos CARTO, pines como círculos de color sin imágenes externas
- Mapa en pantalla con scroll normal para bajar a ver los cines, botones cortos Recargar mapa / Google Maps

## v1.1 (2026-12-05)
- Mapa arreglado: Leaflet por CDN, WebView fuera del scroll, con botón Recargar mapa y Abrir en Google Maps
- Filtros con scroll horizontal para que "Otros" ya no se parta en letras
- Tarjetas de cine con nombre a todo lo ancho y cadena como píldora
- Nuevos colores: Black Metal #0A050C + Prestige Mauve #FBAEE9, acentos #ADDFF1 y #003152

## Qué hace la v1
- **Mapa:** mapa de Mérida con un pin por cada cine (OpenStreetMap + Leaflet, sin llave de API)
- **Cines:** lista de 15 cines en Mérida con buscador y filtro por cadena (Cinépolis, Cinemex, Otros)
- **Detalle de cada cine:** dirección, número de salas, botón "Cómo llegar" (Google Maps), botón "Ver cartelera y comprar boletos" que abre la página oficial de ese cine en el navegador, y botón "Ver ofertas"
- **Ofertas:** ofertas generales verificadas de Cinépolis (Club Cinépolis: martes 2x1, Combo Lunes) y Cinemex (Loop: martes 2x1, lunes y jueves de combo, 2x1 con Visa), con nota de verificar vigencia en taquilla o página oficial
- **Cartelera:** no se guardan películas ni horarios dentro de la app porque cambian cada semana. Cada cine abre su página oficial actualizada para elegir película, ver horarios y comprar boletos.

## Cines incluidos (15, Mérida)
Cinépolis: Altabrisa, Las Américas, Sendero, La Isla, The Harbor, Akrópolis, Plaza Kukulcán, Gran Santa Fe Caucel.
Cinemex: Galerías, Macroplaza, Canek, Itzaes, Uptown, Rex.
Otros: Cines Siglo XXI.
Coordenadas de la Secretaría de Cultura (SIC, datos abiertos de complejos cinematográficos de Yucatán).

## Compilar el APK
Este proyecto se compila en GitHub Actions en la nube, sin necesidad de computadora.

1. En GitHub, crea el archivo `.github/workflows/build-native-apk.yml` con el contenido del workflow de este proyecto (el archivo está en el repo local, la app de GitHub no permite subir workflows por API)
2. Ve a la pestaña Actions en GitHub
3. Espera a que termine la corrida "Build Native APK"
4. Descarga el artefacto `cines-yucatan-native-debug-apk`, extrae el zip y instala `app-debug.apk`

La app usa la misma firma fija que Estatus de Cortinas, así las actualizaciones se instalan encima sin desinstalar ni borrar datos.

## Estructura
- `app/src/main/java/com/pixieyonn/cinesyucatan/MainActivity.kt` - UI principal en Compose (Mapa, Cines, Ofertas)
- `app/src/main/java/com/pixieyonn/cinesyucatan/data/CinesData.kt` - Cines, coordenadas, enlaces de cartelera y ofertas
- `app/src/main/java/com/pixieyonn/cinesyucatan/ui/Theme.kt` - Tema oscuro neón
