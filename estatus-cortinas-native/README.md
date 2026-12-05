# Estatus de Cortinas - App Nativa Android

Aplicación nativa Android en Kotlin con Jetpack Compose para llevar el estatus de cortinas por turno.

## Funcionalidades
- Turno actual (Matutino, Vespertino, Nocturno) con reloj y recordatorio cada 2 horas
- Cortinas Center / Porteo 11 a 19 y Sams 74 a 76
- Estatus: retiro, llena, vacío, corte de marchamos, resguardo (cortina 14 inhabitada)
- Notas rápidas y marca de problemas
- Reporte para copiar o compartir por WhatsApp
- Estadísticas de hoy y de la semana, historial de cambios
- Exportar a CSV y limpiar tablero
- Datos guardados localmente en el dispositivo

## Compilar el APK
Este proyecto se compila en GitHub Actions en la nube, sin necesidad de computadora.

1. Ve a la pestaña Actions en GitHub
2. Ejecuta el workflow "Build Native APK"
3. Descarga el artefacto `estatus-cortinas-native-debug-apk`
4. Instala el APK en tu celular Android

## Estructura
- `app/src/main/java/com/pixieyonn/estatuscortinas/MainActivity.kt` - UI principal en Compose
- `app/src/main/java/com/pixieyonn/estatuscortinas/data/` - Modelos y almacenamiento local
- `app/src/main/java/com/pixieyonn/estatuscortinas/ui/Theme.kt` - Tema claro/oscuro

## Versión web
La versión PWA sigue disponible en `estatus-cortinas/` dentro del mismo repo.
