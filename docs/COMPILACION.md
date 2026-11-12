# Compilar

## Requisitos

- JDK 17.
- Android SDK Platform 34 y herramientas de compilación, con su licencia aceptada por quien compila.
- El wrapper incluido descarga y verifica Gradle 8.9; Android Gradle Plugin 8.5.2 se resuelve desde Google/Maven Central.

Configura `JAVA_HOME` y `ANDROID_HOME`, o crea tu `local.properties` con `sdk.dir`. Ese archivo no se publica.

```sh
bash tools/check-core.sh
bash gradlew --no-daemon assembleDebug lintDebug
```

En Windows:

```powershell
./tools/Build-Android.ps1 -JdkRoot 'C:/ruta/al/jdk-17' -SdkRoot 'C:/ruta/al/sdk' -Check
```

La salida de desarrollo es `app/build/outputs/apk/debug/app-debug.apk`. Usa una clave de depuración y no sustituye una instalación oficial firmada con otra clave. Prueba en un emulador o teléfono de desarrollo.

## Distribución propia

`assembleRelease` genera una APK sin firmar si no se proporciona una clave local. Puedes firmarla con las herramientas oficiales de Android o usar la configuración opcional del proyecto:

- Coloca tu propio keystore en `private/taller.jks`, con alias `taller`.
- Proporciona su contraseña mediante `IPTV_TALLER_KEY_PASS` en el entorno. La misma contraseña se utiliza para almacén y clave en esta configuración.
- Ejecuta `bash gradlew --no-daemon assembleRelease lintVitalRelease`.

La clave oficial no se incluye en el repositorio ni en la APK descargable. No subas el keystore ni su contraseña. Una firma distinta requiere otra instalación o identidad de app y no actualiza sobre la oficial conservando sus datos.

## Pruebas

`tools/check-core.sh` compila el núcleo sin Android y ejecuta las comprobaciones sintéticas. No requiere una lista real ni Internet. En Windows, `Build-Android.ps1 -Check` ejecuta esas comprobaciones antes de compilar.

El flujo de GitHub Actions compila una APK de desarrollo y ejecuta lint. Sus artefactos son para pruebas; las APK oficiales firmadas se distribuyen en **Releases**.

La revisión física de guardar, compartir, accesibilidad, tamaño de texto y conexión de red sigue siendo necesaria para cambios de interfaz o integración Android. Consulta [Validación](VALIDACION.md).
