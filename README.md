# Nudge Tags (Android)

App para leer, grabar, proteger y bloquear chips NFC, con inventario por cliente y categoría. Kotlin + Jetpack Compose, minSdk 26.

## Compilar el APK

**GitHub Actions (sin instalar nada):** subí la carpeta a un repo → pestaña *Actions* → *Build APK* → *Run workflow* → bajá el artefacto `nudge-tags-apk` (`app-release.apk`).

**Local:** Android Studio o `./gradlew assembleRelease` (JDK 17 + Android SDK 35). Sale en `app/build/outputs/apk/release/app-release.apk`.

El APK sale firmado con la clave debug: se instala directo en el celular (permitir "orígenes desconocidos"). Para Play Store hace falta un keystore propio.

## Estructura

```
app/src/main/java/com/nudge/tags/
  MainActivity.kt        Reader mode NFC + puente a Compose
  AppVm.kt               Estado: operación pendiente, resultado, inventario, tema
  nfc/Nfc.kt             Leer, grabar NDEF, contraseña y bloqueo NTAG213/215/216, borrar
  data/Store.kt          JSON local (chips, clientes, categorías) + Vault (Keystore)
  ui/theme/              Paleta Dimension oscuro/claro + tipografía DM Sans / Geist
  ui/components/         Panel, Btn, Choices, Field, Tile, FloatingNav, TagCard, ScanSheet
  ui/screens/            Home, Leer, Grabar, Seguridad, Inventario, Clientes, Ajustes
  ui/NudgeApp.kt         Rutas + transiciones
```

## Cómo funciona la seguridad

- **Contraseña:** NTAG21x `PWD_AUTH`. Protege la escritura (AUTH0 = página 4); opcionalmente también la lectura. La clave de 32 bits se deriva de la contraseña con SHA-256; se guarda cifrada (Android Keystore, AES-GCM) para reutilizarla al reescribir el chip.
- **Bloqueo permanente:** `Ndef.makeReadOnly()`. Irreversible.
- Los chips que no son NTAG21x se leen y graban igual (NDEF), pero sin contraseña.

## Funciones avanzadas

- **Bloqueo de la app:** Ajustes → Bloquear la app. Usa el PIN/patrón/huella del celular al abrir y tras 30 s en segundo plano; oculta la app en recientes y bloquea capturas.
- **Datos en vivo (NTAG21x):** al grabar un enlace se elige UID, contador o ambos. El chip escribe solo esos datos en `?t=` cada vez que se lee (espejo ASCII). El UID llega como 14 hex; el contador como 6 dígitos (`UIDxCONTADOR` si son ambos). El contador solo sube e incluye las lecturas de esta app.
- **Resetear:** Seguridad → Resetear. Quita la contraseña (usa la guardada o la que ingreses), borra el contenido y apaga los datos en vivo. No deshace el contador de toques ni el bloqueo permanente.
- **Clonar:** Grabar → Clonar. Copia el contenido de un chip y lo pega en uno o varios (modo lote). No copia contraseña, bloqueo ni datos en vivo.
- **Plantillas:** carnet de socio, llavero de taller, cartel de departamento, garantía, mesa, autenticidad de producto, WhatsApp. Usan la URL base de Ajustes.

## Probar

Necesita un celular con NFC y chips reales; no hay tests automáticos. Probá primero con un chip descartable: grabar, poner contraseña, intentar grabar sin ella, quitarla. Para datos en vivo: grabar con "UID + contador", abrir el enlace con otro celular y comprobar que `t=` trae el UID y un número que sube.
