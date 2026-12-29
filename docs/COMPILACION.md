# Compilar

## Requisitos

- JDK 17.
- Android SDK Platform 34 y herramientas de compilación, con su licencia aceptada por quien compila.
- El wrapper incluido descarga y verifica Gradle 8.9. Android Gradle Plugin 8.5.2 se resuelve desde Google y Maven Central.

Configura `JAVA_HOME` y `ANDROID_HOME`, o crea tu `local.properties` con `sdk.dir`. Ese archivo no se publica.

```sh
bash tools/check-core.sh
bash gradlew --no-daemon assembleDebug lintDebug
```

En Windows, coloca el checkout en una ruta que use solo caracteres ASCII, por ejemplo, `C:/src/iptv-taller`.

```powershell
./tools/Build-Android.ps1 -JdkRoot 'C:/ruta/al/jdk-17' -SdkRoot 'C:/ruta/al/sdk' -Check
```

La salida de desarrollo es `app/build/outputs/apk/debug/app-debug.apk`. Por defecto usa una clave de depuración. Para probarla, usa un emulador o teléfono de desarrollo. Android exige la misma firma para actualizar una instalación existente.

## Distribución propia

`assembleRelease` genera una APK sin firmar si no se proporciona una clave local. Puedes firmarla con las herramientas oficiales de Android o usar la configuración opcional del proyecto:

- Coloca tu propio keystore en `private/taller.jks` o indica su ruta mediante `IPTV_TALLER_KEYSTORE`. Usa el alias `taller`.
- Proporciona su contraseña mediante `IPTV_TALLER_KEY_PASS` en el entorno. La misma contraseña se utiliza para almacén y clave en esta configuración.
- Ejecuta `bash gradlew --no-daemon assembleRelease lintVitalRelease`. En Windows, añade `-Release` al comando de PowerShell anterior.

Mantén el keystore y su contraseña fuera del control de versiones. La 1.1.0 tiene el paquete `es.xuxym.iptvtaller` y el código de versión 3. Instalarla sobre la 1.0.0 con la firma oficial conserva los datos. Para instalar una variante con otra firma en el mismo teléfono, usa un identificador de aplicación distinto.

## Pruebas

`tools/check-core.sh` compila el núcleo sin Android y ejecuta `CoreSelfTest`, `StreamingSelfTest`, `NetworkSelfTest` y `GuideSelfTest`. Las pruebas de escala y XMLTV usan un límite de 96 MiB de memoria de Java. `NetworkSelfTest` levanta un servidor HTTP en la interfaz local. Las cuatro suites funcionan sin listas privadas ni acceso a Internet. En Windows, `Build-Android.ps1 -Check` ejecuta esas comprobaciones antes de compilar.

GitHub Actions compila una APK de desarrollo con firma de depuración y ejecuta lint. La APK oficial estable 1.0.0 está en Releases. La actualización 1.1.0 está en revisión en el [PR #1](https://github.com/ByXuXy88/iptv-taller/pull/1).

`app/src/androidTest` contiene una instrumentación opcional para verificar la app de distribución con un APK de pruebas firmado por su autor. El APK de distribución excluye ese código. Las pruebas pueden usar la pantalla y modificar el proyecto activo. Para ejecutarlas sobre un dispositivo con datos, hace falta una copia de seguridad autorizada y disponer de la pantalla.

Comprueba en un dispositivo los cambios que afecten al guardado, al menú de compartir, a la accesibilidad, al tamaño de texto o a la conexión de red. [Validación de 1.1.0 e historial de 1.0](VALIDACION.md).
