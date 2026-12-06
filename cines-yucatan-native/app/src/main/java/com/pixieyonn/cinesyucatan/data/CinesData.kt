package com.pixieyonn.cinesyucatan.data

import java.time.DayOfWeek

data class Cinema(
    val id: String,
    val name: String,
    val chain: String,
    val address: String,
    val lat: Double,
    val lon: Double,
    val screens: Int,
    val ticketUrl: String,
    val ticketLabel: String = "Ver cartelera y comprar boletos",
    // Formatos especiales verificados en la web oficial de cada cadena
    // (cartelera y páginas de formato). Sin IMAX: en Mérida no hay sala
    // IMAX actualmente según el listado de salas IMAX en México.
    val formats: List<String> = emptyList()
)

data class Offer(
    val chain: String,
    val title: String,
    val detail: String,
    val validity: String,
    // Días de la semana en que aplica. Vacío = aplica cualquier día.
    val days: Set<DayOfWeek> = emptySet()
)

object CinesData {
    const val CINEMEX_MERIDA_URL = "https://cinemex.com/cartelera/zona-86/merida"
    const val CINEPOLIS_MERIDA_URL = "https://cinepolis.com/cartelera/merida"

    val FORMATS = listOf("VIP", "Platino", "3D", "4DX")

    val CINEMAS = listOf(
        Cinema("altabrisa", "Cinépolis Altabrisa", "Cinépolis", "Calle 7 núm. 45, Col. Maya, 97134", 21.01877, -89.58501, 10, "https://cinepolis.com/mx?cinema=cinepolis-merida-altabrisa", formats = listOf("VIP", "3D")),
        Cinema("las-americas", "Cinépolis Las Américas", "Cinépolis", "Calle 21 núm. 331 x 50 y 52, Plaza Las Américas, Col. Miguel Hidalgo, 97220", 20.99236, -89.64881, 14, "https://cinepolis.com/mx?cinema=cinepolis-plaza-las-americas-merida", formats = listOf("4DX", "3D")),
        Cinema("sendero", "Cinépolis Sendero Mérida", "Cinépolis", "Calle 14 núm. 70, Col. Chuminópolis, 97158", 20.97649, -89.59765, 12, "https://cinepolis.com/mx?cinema=cinepolis-sendero-merida", formats = listOf("3D")),
        Cinema("la-isla", "Cinépolis La Isla Mérida", "Cinépolis", "Calle 88 núm. 608, Mall La Isla Cabo Norte, Col. del Parque, 97160", 21.05731, -89.59457, 8, "https://cinepolis.com/mx?cinema=cinepolis-la-isla-merida", formats = listOf("3D")),
        Cinema("harbor", "Cinépolis The Harbor", "Cinépolis", "Av. Prol. Paseo de Montejo esq. Periférico Manuel Berzunza, Zona Industrial, 97115", 21.04599, -89.63168, 8, "https://cinepolis.com/mx?cinema=cinepolis-the-harbor-merida", formats = listOf("VIP", "3D")),
        Cinema("akropolis", "Cinépolis Akrópolis", "Cinépolis", "Calle 74 núm. 430 entre 61 y 65, Fracc. Las Américas, 97302", 21.06211, -89.64407, 5, "https://cinepolis.com/mx?cinema=cinepolis-akropolis", formats = listOf("3D")),
        Cinema("kukulcan", "Cinépolis Plaza Kukulcán", "Cinépolis", "Calle 99 núm. 300, Col. Ampliación Salvador Alvarado Sur, 97196", 20.94097, -89.59187, 7, "https://cinepolis.com/mx?cinema=cinepolis-plaza-kukulcan-merida"),
        Cinema("caucel", "Cinépolis Gran Santa Fe Caucel", "Cinépolis", "Blvd. Chahue s/n, Caucel", 21.00676, -89.68857, 9, "https://cinepolis.com/mx?cinema=cinepolis-gran-santa-fe-caucel-merida", formats = listOf("3D")),
        Cinema("galerias", "Cinemex Galerías Mérida", "Cinemex", "Calle 60 núm. 299, Carr. Mérida-Progreso km 8.5, Col. Revolución, 97143", 21.03895, -89.63137, 10, "https://cinemex.com/cine/217/galerias-merida", formats = listOf("Platino", "3D")),
        Cinema("macroplaza", "Cinemex Macroplaza Mérida", "Cinemex", "Calle 33 núm. 200-A esq. Chichi Suárez, Col. Itzimná Polígono 108, 97143", 20.99906, -89.57441, 10, "https://cinemex.com/cine/219/macroplaza-merida", formats = listOf("3D")),
        Cinema("canek", "Cinemex Canek", "Cinemex", "Av. Canek Calle 59-A núm. 277, Fracc. Yucalpeten, 97238", 20.99, -89.66194, 12, "https://cinemex.com/cine/216/canek"),
        Cinema("itzaes", "Cinemex Itzaes", "Cinemex", "Av. Itzaes 544, Itzaes, 97000", 20.95938, -89.64102, 7, "https://cinemex.com/cine/397/itzaes"),
        Cinema("uptown", "Cinemex Uptown Mérida", "Cinemex", "Plaza Uptown, Av. Correa Rachó 34 x Av. José Vasconcelos, Col. Vista Alegre, 97134", 21.0121, -89.58309, 6, "https://cinemex.com/cine/340/uptown-merida"),
        Cinema("rex", "Cinemex Rex Mérida", "Cinemex", "Calle 57 núm. 553-B por 72, frente al Parque de Santiago, Centro, 97121", 20.97105, -89.62969, 2, CINEMEX_MERIDA_URL),
        Cinema("siglo-xxi", "Cines Siglo XXI", "Otros", "Calle 60 Norte 299, Ex-Cordemex, Col. Revolución, 97118", 21.03304, -89.62999, 6, "https://www.google.com/maps/search/?api=1&query=Cines+Siglo+XXI+Merida", "Ver en Google Maps")
    )

    val OFFERS = listOf(
        Offer("Cinépolis", "Martes 2x1", "Boletos al 2x1 todos los martes con Club Cinépolis, en todos los formatos.", "Todos los martes · con Club Cinépolis", setOf(DayOfWeek.TUESDAY)),
        Offer("Cinépolis", "Combo Lunes", "2 boletos + palomitas jumbo + 2 refrescos jumbo con Club Cinépolis. El precio varía por cine, verificar en taquilla.", "Todos los lunes · con Club Cinépolis", setOf(DayOfWeek.MONDAY)),
        Offer("Cinépolis", "2x1 con Mastercard", "Boletos 2x1 pagando con Mastercard en la web o app de Cinépolis, según la promoción vigente.", "Según vigencia · web/app"),
        Offer("Cinemex", "Martes 2x1", "Boletos al 2x1 todos los martes con Cinemex Loop.", "Todos los martes · con Cinemex Loop", setOf(DayOfWeek.TUESDAY)),
        Offer("Cinemex", "Lunes de combo", "Combo a precio preferencial los lunes con Cinemex Loop: 2 boletos + palomitas grandes + 2 refrescos grandes en salas tradicionales.", "Todos los lunes · con Cinemex Loop", setOf(DayOfWeek.MONDAY)),
        Offer("Cinemex", "Jueves de combo", "Combo de estreno a precio preferencial los jueves con Cinemex Loop.", "Todos los jueves · con Cinemex Loop", setOf(DayOfWeek.THURSDAY)),
        Offer("Cinemex", "Refill a precio especial", "Refill de palomitas y/o refresco a precio especial para miembros Cinemex Loop.", "Con Cinemex Loop"),
        Offer("Cinemex", "2x1 con Visa", "Boletos 2x1 en canales digitales de Cinemex (web/app) pagando con Visa. No aplica en IMAX, 3D ni 4D.", "Vigente al 31 dic 2026 · web/app")
    )
}
