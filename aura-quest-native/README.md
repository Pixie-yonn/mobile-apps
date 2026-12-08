# Aura Quest

RPG 2D pixel art para Android (Kotlin + Jetpack Compose), v1.0.

Un mundo top-down para explorar: camina con el joystick virtual, pica rocas
para conseguir mineral, tala árboles para madera, guarda todo en la mochila,
habla con Kikiki, pelea contra slimes, sube de nivel y brilla con tu aura dorada.

## Cómo se juega (v1)

- **Moverse:** joystick virtual abajo a la izquierda (arrastra el dedo).
- **Picar:** acércate a una roca y toca el botón ⛏️ o la roca. 3 golpes = +1-3
  mineral (a veces una gema). La roca reaparece a los 30 s.
- **Talar:** acércate a un árbol y toca ⛏️. +2 madera (10 s de espera por árbol).
- **Pelear:** los slimes verdes te persiguen si te acercas y te muerden al
  contacto. Toca el botón ⚔️ o al slime para atacar. Al derrotarlo da XP y
  botín (mineral, poción o gema).
- **Mochila:** botón 🎒 arriba a la derecha. Toca una poción para usarla (+30 HP).
- **Kikiki:** acércate al NPC de pelo morado y toca 💬 para hablar.
- **Nivel:** con XP subes de nivel: más vida máxima y más ataque.
- **Aura:** brillo dorado pulsante alrededor del héroe, partículas al recoger
  mineral y al subir de nivel.
- **Guardado:** inventario, nivel, XP y vida se guardan en SharedPreferences.

## Proyecto

- Paquete: `com.pixieyonn.auraquest`
- minSdk 26, targetSdk/compileSdk 34
- Firma fija reutilizada de Estatus/Cines (keystore base64 en
  `keystore/release.keystore.b64`): las actualizaciones se instalan encima sin
  perder datos.
- Arte pixel art en `assets-b64/` (PNG como texto base64, se decodifican al
  compilar a `res/drawable`, igual que el ícono de Cines). Los sprites se
  generaron sobre fondo magenta #FF00FF y el juego lo vuelve transparente
  (chroma key en `Sprites.kt`).
- Sin sonido en v1. Un jugador (sin multijugador en línea: eso necesita un
  servidor prendido 24/7).

## Compilar

El build se hace con GitHub Actions (el usuario no tiene computadora):

1. Crear el workflow `.github/workflows/build-aura-quest-apk.yml` a mano en la
   web de GitHub (la GitHub App no tiene permiso para subir workflows).
2. Al hacer push de `aura-quest-native/`, Actions compila y deja el artefacto
   `aura-quest-native-debug-apk` con el APK.
3. Descargar el zip del artefacto, extraer el APK e instalarlo encima.
