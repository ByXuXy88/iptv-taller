# Arquitectura

IPTV Taller es una aplicación Android nativa en Java. No usa WebView, Node ni un servidor local durante la ejecución. Parte de las reglas de la herramienta local anterior y las implementa para procesar los archivos en el teléfono.

| Componente | Responsabilidad |
|:--|:--|
| `Core.java` | M3U, XMLTV, reglas, asociaciones, orden, favoritos, exportación y verificación. No depende de Android. |
| `Streaming.java` | Recorrido de archivos por registros, catálogo bajo demanda sin retenerlo, salidas y verificación incremental. |
| `Presets.java` | Fuentes y correspondencias públicas revisadas. No contiene listas del usuario. |
| `Network.java` | Descargas con límites y redirecciones acotadas, fuentes de cabecera y caché de guías. |
| `ConfigStore.java` | Perfil JSON y exportación que omite URLs de fuentes personalizadas. |
| `Reports.java` | Informes, catálogo de guías y archivos auxiliares. |
| `ResultProvider.java` | Lectura de archivos de resultado concedida al destinatario de compartir. |
| `MainActivity.java` | Interfaz, preparación en segundo plano dentro de la app, selector de archivos y revisión. |

## Flujo

1. Crear un proyecto privado y guardar el original.
2. Leer UTF-8 y registros `EXTINF` uno a uno, conservando en memoria los directos y sus opciones. El catálogo permanece respaldado por el archivo original.
3. Leer fuentes XMLTV propias de la lista y fuentes activadas, con caché diaria.
4. Aplicar reglas de exclusión, organización y coincidencias EPG conservadoras.
5. Escribir archivos nuevos y verificar por recorrido incremental los enlaces y opciones de directos y la huella exacta y orden de los bloques VOD, sin cargar una segunda copia de la M3U.
6. Guardar informe y perfil, y permitir que Android exporte o comparta el resultado.

## Límites de diseño

La app no conoce los contenidos de una señal de vídeo ni deduce que dos canales sean el mismo solo por parecerse sus nombres. Una asociación automática requiere los criterios implementados y los casos ambiguos se dejan pendientes. Los avisos genéricos se muestran por separado de una guía detallada.

Las guías XMLTV se leen con SAX, descompresión acotada y rechazo de declaraciones de entidades. No se resuelven DTD externos. No se realizan solicitudes a enlaces de vídeo ni a logos durante la preparación.

Los eventos XMLTV se almacenan en un spool temporal por fuente. Los metadatos retenidos tienen un presupuesto conservador de 12 MiB por guía y 32 MiB en conjunto; no equivalen a una medida del heap total. Los límites de una entrada son 1 MiB, 100 MiB por M3U y 25.000 directos para ordenar. La transferencia dura como máximo tres minutos y admite hasta cinco redirecciones. Una fuente demasiado grande se declara pendiente; no se omiten controles para presentarla como válida. Los resultados se publican en un proyecto nuevo al terminar y el último proyecto correcto permanece disponible ante un fallo o cancelación.

La importación SAF espera datos en intervalos acotados y cierra el descriptor al cancelar; no deja un hilo permanentemente esperando una tubería vacía. Al primer arranque de cada proceso se retiran únicamente los temporales reconocidos de guías, sin borrar las cachés válidas. Las guías Xtream derivadas se conservan en un metadato privado de hasta 16 KiB, fuera del directorio exportable: reaplicar las reglas sobre ese original mantiene la misma fuente y sus asociaciones. Una URL nueva o un archivo externo no heredan ese metadato.

El JSON y HTML de informe y el catálogo de guías se escriben por elementos. La interfaz carga como máximo 5.000 filas de revisión y 500 retirados; el informe exportado conserva el detalle completo. Las películas y episodios no se convierten en filas de interfaz.

La interfaz solo mantiene el dispositivo despierto durante el trabajo visible. No instala servicios de actualización periódica ni requiere un PC encendido. Android puede detener un proceso en segundo plano: mantén la app abierta mientras prepara.

El diseño usa azul noche `#0B111B`, tarjetas `#142131`, verde menta `#A5EFD4`, texto `#E6EEF5`, texto secundario `#9CADC1` y ámbar `#EDCF94` para revisión.
