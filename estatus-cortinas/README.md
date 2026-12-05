# Estatus de Cortinas

Aplicación para celular para llevar el estatus de cortinas por turno.

## Qué hace
- Tablero Center / Porteo (cortinas 11 a 19) y Sams (74 a 76)
- Estatus: retiro, llena, vacío, corte de marchamos, resguardo
- Notas rápidas y marca de problemas
- Turno actual con reloj y recordatorio cada 2 horas
- Reporte para copiar o compartir por WhatsApp
- Estadísticas de hoy y de la semana, historial de cambios
- Exportar a CSV y descargar el código HTML

## Cómo usarla en el celular
Esta versión es una PWA (Progressive Web App). Puedes instalarla desde el navegador:
1. Abre `index.html` en tu celular o súbela a un servidor estático
2. En Chrome Android usa "Instalar aplicación" o "Agregar a pantalla de inicio"
3. En iPhone usa Compartir > Agregar a inicio

Los datos se guardan localmente en el navegador (localStorage) de cada dispositivo.

## Estructura
- `index.html` - aplicación completa en un solo archivo
- `manifest.webmanifest` - configuración para instalarla como app
- `icon.svg` - icono

## Próximos pasos para app nativa
Para generar un APK de Android se puede envolver con Capacitor:
1. Instalar Node.js y Capacitor
2. Crear proyecto Capacitor apuntando a esta carpeta como `webDir`
3. Ejecutar `npx cap add android` y `npx cap sync`
4. Abrir en Android Studio para compilar
