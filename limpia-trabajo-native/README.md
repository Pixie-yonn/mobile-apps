# Limpia Trabajo

App nativa de Android (Kotlin + Jetpack Compose) que encuentra en la galería
las fotos de la tabla del trabajo y ayuda a moverlas a la papelera.

## Cómo detecta

La tabla se repite con el mismo formato aunque cambien los datos y el
encuadre (vertical/horizontal, Excel o correo, tabla completa o parcial).
La app combina tres señales, todo en el teléfono y sin internet:

1. **Etiquetas fijas** leídas con OCR local (ML Kit): PROVEEDOR, FOLIO,
   LÍNEA, OPERADOR, TRACTO, PLACAS, etc. Los valores que cambian se ignoran.
2. **Colores de las celdas**: bloques verdes, beige y azules en filas.
3. **Estructura de rejilla**: muchas líneas rectas horizontales y verticales.

Con 3 a 5 ejemplos elegidos desde la galería, la app afina qué etiquetas se
repiten en ese formato y el umbral de verde.

## Seguridad

- Nada se borra automáticamente.
- Las coincidencias **seguras** vienen marcadas; las **dudosas** nunca.
- Opción de conservar la más reciente.
- Al mover a la papelera, Android pide confirmación y las imágenes se pueden
  recuperar desde la papelera de la galería durante un tiempo.
- El análisis es 100% local: las fotos no salen del teléfono.

## Compilar

Requiere JDK 17 y Android SDK 34.

```bash
gradle wrapper --gradle-version 8.9
./gradlew assembleDebug
```

APK en `app/build/outputs/apk/debug/app-debug.apk`, firmado con la misma
llave fija que las demás apps para poder actualizar encima.
