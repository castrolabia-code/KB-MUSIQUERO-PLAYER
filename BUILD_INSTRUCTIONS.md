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
El repositorio es público: las imágenes personales no se versionan. Opciones:
1. Cargarlas desde la app: Configuración → Fotografía y Configuración → Logotipo.
2. Compilar localmente un APK privado que ya las incluya (solo en ese APK, generado en `build/`, ignorado por git):
   ```bash
   ./gradlew assembleDebug -PkbPrivatePhoto=/ruta/foto.jpg -PkbPrivateLogo=/ruta/logo.jpg
   ```
   Al primer inicio la app importa esas imágenes a su almacenamiento interno privado. **No distribuir ese APK
   públicamente.** CI nunca pasa estas propiedades.
3. Ícono privado del lanzador: `-PkbPrivateIcon=/ruta/foreground.png` (opcional `-PkbPrivateIconBg=#FF090909` para el
   color de fondo de la capa; PNG cuadrado de capa adaptativa,
   108 dp; el motivo y el texto dentro del círculo central de 72 dp). Reemplaza el ícono solo en ese APK.
4. Capturas locales: `./gradlew recordPaparazziDebug -PkbPrivatePhoto=... -PkbPrivateLogo=...`; mover el PNG
   `*private*` fuera del repo (está en `.gitignore`).

## Instalar en un teléfono
Descargar el artefacto `apk-debug` de GitHub Actions (o compilar) e instalar con `adb install app-debug.apk`
o abriéndolo en el teléfono (permitir "instalar apps desconocidas").
