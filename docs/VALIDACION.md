# Comprobaciones

## Versión 1.1.0 · 29 de diciembre de 2026

Actualización instalada sobre la versión 1.0 con el mismo paquete `es.xuxym.iptvtaller`, certificado y usuario de Android. Se cotejó el perfil exportado antes y después: conserva las reglas. No se borraron los proyectos históricos ni las listas anteriores del reproductor. La APK de distribución no es depurable; el componente opcional de instrumentación es otra APK y no forma parte de ella.

### Preparación y memoria

- Las cuatro suites `CoreSelfTest`, `StreamingSelfTest`, `NetworkSelfTest` y `GuideSelfTest` pasan. Se ejecutaron `assembleRelease`, `lintDebug` y `lintVitalRelease`.
- Escala sintética: **278.192 entradas / 75.780.243 bytes**, con **96 MiB de heap** en la JVM. Conserva 3.971 directos y 274.221 entradas bajo demanda, sin acumular el catálogo en memoria.
- En el móvil Android 17 se preparó la lista real completa de **278.192 entradas / 67.849.417 bytes**, sin `OutOfMemoryError`. Este resultado no es una medición del pico de RAM del dispositivo.
- Con el perfil conservado salieron **3.971 directos, 55.354 películas y 218.577 entradas de series**; 290 entradas se retiraron por las reglas. Se completaron **96 logos** y se generaron **55 favoritos de fútbol**.
- Cobertura de esa prueba: **419 señales con guía detallada**, 32 con programación genérica y 3.520 pendientes. No se inventó programación para las pendientes. Estas cifras cambian con las listas y las fuentes; no son constantes del programa.
- Un cotejo independiente y también incremental verificó los enlaces y opciones de los directos, la copia original y los bloques VOD conservados en el mismo orden y sin modificaciones. La M3U completa final pesa **67.742.754 bytes**; las salidas ligera y fútbol contienen 3.971 y 55 registros, respectivamente.

### Entrada, errores y recuperación

En el móvil pasaron la descarga por URL de una lista sintética pública, la lectura del archivo real, la cancelación, el error de certificado HTTPS y la conservación del último resultado correcto. La URL sintética contiene dos directos y dos entradas VOD; la lista real se probó por archivo, no mediante una descarga satisfactoria desde el proveedor.

Las pruebas de red ejercitan un servidor HTTP local controlado: límites por tamaño anunciado y por bytes recibidos, transferencia incompleta, respuestas parciales rechazadas, plazos, cancelación, caché válida ante fallo de guía y recuperación de una caché corrupta. El caso TLS utiliza un certificado de prueba cuyo nombre no coincide; no se desactiva la verificación. La prueba física del error utilizó igualmente un host de prueba con certificado incorrecto.

En el teléfono también pasaron tres cancelaciones consecutivas de un proveedor SAF con tuberías vacías y una importación posterior: los hilos vuelven a estar disponibles. Las regresiones de red comprueban que reaplicar reglas conserva la fuente Xtream y sus asociaciones, que una entrada nueva no la hereda y que la limpieza de temporales deja intactas las guías en caché.

El XMLTV se procesa con SAX y eventos temporales en disco. Se probaron entidades rechazadas, fragmentos UTF-8 acotados, presupuesto de metadatos y canales con 48 nombres alternativos legítimos. Los informes y las vistas de revisión no cargan el catálogo VOD completo.

### Entrega al reproductor

En **IPTV Extreme Pro 133.0**, `ACTION_VIEW` para M3U resuelve a su pantalla de inicio, pero no importó el archivo recibido; `ACTION_SEND` no ofreció un receptor compatible. El botón de IPTV Taller muestra por ello el flujo comprobado **Listas → Añadir lista → Fichero o enlace a la lista** y permite abrir la app. El proveedor de resultados sí permite leer la M3U con permiso temporal; eso no equivale a que el reproductor la importe.

Se añadieron tres listas nuevas por archivo, conservando las anteriores:

| Salida | Resultado observado |
|:--|:--|
| Completa | Abre y permite navegar por directos y por categorías de películas y series. |
| Solo directos | Abre sin el catálogo VOD; muestra programación en TDT, deportes y documentales. |
| Fútbol | Abre como lista independiente y muestra las alternativas de calidad con programación. |

Se revisaron logos visibles y programación en varios canales sin reproducirlos previamente. La configuración EPG y las cachés que IPTV Extreme ya tenía se conservaron: la prueba demuestra visualización con esa configuración, no un reproductor recién instalado. No se verificó la reproducción de todos los enlaces ni la disponibilidad de todas las imágenes remotas. Al terminar se restauró la lista que estaba activa antes de la prueba.

### Portal, alojamiento y límites pendientes

El [portal oficial](https://www.iptvextreme.eu/) ofrece **Add Playlist** y, por separado, **Upload Complete Backup**. No se encontró un contrato oficial documentado para importar una M3U mediante intent Android, convertirla en favoritos nativos o enlazar directamente a un formulario con parámetros. La aplicación abre el portal sin incorporar enlaces privados ni automatizar formularios.

No se ha identificado un alojamiento privado autorizado ni acceso del panel del proveedor para subir el archivo preparado. Por ello no se genera una URL de salida: hace falta un servidor que entregue esa M3U y un acceso que el reproductor de destino pueda utilizar. El Streamer no estaba disponible mediante una conexión autorizada durante estas pruebas; su entrega queda pendiente. No se alteró su lista activa.

Las listas, guías, credenciales, perfiles y capturas privadas de validación no se distribuyen en el repositorio.

[Resumen estructurado y huella de la APK](pruebas-1.1.0.json).

## Historial de comprobaciones de la versión 1.0

La app Android y su núcleo se han compilado con las herramientas locales existentes. La APK final está firmada y se ha comprobado que no es depurable. Solo declara el permiso de Internet; el guardado se realiza mediante el selector de documentos de Android.

## Núcleo

`test/CoreSelfTest.java` comprueba copias íntegras, conservación de enlaces y opciones, VOD sin modificaciones, separación de señales alternativas, duplicados, favoritos por identidad del canal, ausencia de filtro regional, bucles reconocidos, asociaciones EPG inequívocas frente a ambiguas, avisos genéricos, XML malformado, entidades rechazadas y exportación con fuentes EPG en la cabecera.

También se procesó la lista completa de 57.464 registros y se cotejó el resultado con la versión de escritorio. Las listas y guías privadas utilizadas no se distribuyen.

## Prueba física

Móvil A024 con Android 17. Se instaló y ejecutó la app real; la preparación se lanzó desde su botón de pantalla.

- Lista privada: 578 canales en directo y 56.886 entradas bajo demanda, conservados. La preparación con guías en caché terminó en aproximadamente 33 segundos. Este tiempo no incluye la descarga de guías nuevas y variará según el teléfono y la conexión.
- En el momento de la prueba: 331 señales con guía detallada, 30 con programación genérica y 217 pendientes. La cobertura depende de los datos de las fuentes y su vigencia; no se garantiza guía para todas las señales.
- Lista pública por URL: se descargaron y procesaron 285 entradas desde el teléfono, con generación de resultado y copia original.
- El proveedor de archivos de la app permitió leer la M3U para compartirla.
- Se abrió el selector de Android con el botón **Guardar M3U preparada**, se eligió un nombre nuevo en Descargas y se guardó un archivo de 14.018.358 bytes. Se volvió a leer desde el PC y se comprobaron los 57.464 registros: mismo conjunto de enlaces y opciones de reproducción, y todos los registros VOD intactos.
- La salida adicional de solo directos se comprobó con el mismo número de canales en directo del resultado principal.
- El componente temporal de pruebas se retiró. La versión final quedó instalada con la copia privada verificada.

Las pruebas no importaron la lista en IPTV Extreme ni alteraron los televisores. No se reprodujeron canales ni se probaron sus conexiones de vídeo. La detección de las fuentes EPG de la cabecera por cada reproductor se mantiene como una dependencia de ese reproductor y su configuración.

## Preparación de la primera versión pública 1.0.0

La revisión completa de lint detectó un atributo de navegación de API 27 en el tema general. Se trasladó a recursos `values-v27`, conservando el tema base para API 26 y el aspecto en Android posteriores. El motor de preparación y los controles conservan el código de la prueba física descrita. La primera APK pública usa versión 1.0.0 y código 2 para actualizar la compilación local previa con la misma firma.
