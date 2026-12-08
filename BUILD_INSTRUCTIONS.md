# Instrucciones de compilación

## Requisitos
JDK 17+ · Android SDK con `platforms;android-35`, `build-tools;35.0.0` · (Gradle se descarga con el wrapper 8.14.3).

```bash
export ANDROID_HOME=/ruta/al/android-sdk
./gradlew testDebugUnitTest      # pruebas + capturas
./gradlew lintDebug              # análisis estático
./gradlew assembleDebug          # APK instalable: app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease bundleRelease   # release (sin firmar si no hay claves)
./gradlew recordPaparazziDebug   # regenerar capturas en app/src/test/snapshots/images
```

## Firma de distribución (nunca en el repo)
Variables de entorno leídas por `app/build.gradle.kts`: `KB_KEYSTORE_PATH`, `KB_KEYSTORE_PASSWORD`, `KB_KEY_ALIAS`, `KB_KEY_PASSWORD`.
En GitHub: secretos `KB_KEYSTORE_B64` (keystore en base64), `KB_KEYSTORE_PASSWORD`, `KB_KEY_ALIAS`, `KB_KEY_PASSWORD`.
Crear un keystore:
```bash
keytool -genkeypair -v -keystore kb-release.jks -keyalg RSA -keysize 4096 -validity 10000 -alias kbmusiquero
```

## Edición privada con la foto de Pedro
El repositorio es público: la foto no se versiona. Opciones: cargarla desde la app (Configuración → Fotografía), o
generar capturas locales con `-PkbPrivatePhoto=/ruta/foto.jpg` (la imagen resultante debe quedar fuera del repo).

## Instalar en un teléfono
Descargar el artefacto `apk-debug` de GitHub Actions (o compilar) e instalar con `adb install app-debug.apk`
o abriéndolo en el teléfono (permitir "instalar apps desconocidas").
