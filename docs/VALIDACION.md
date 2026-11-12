# Comprobaciones de la versión 1.0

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
