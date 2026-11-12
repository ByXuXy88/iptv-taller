# Arquitectura

IPTV Taller es una aplicación Android nativa en Java. No usa WebView, Node ni un servidor local durante la ejecución. Parte de las reglas de la herramienta local anterior y las implementa para procesar los archivos en el teléfono.

| Componente | Responsabilidad |
|:--|:--|
| `Core.java` | M3U, XMLTV, reglas, asociaciones, orden, favoritos, exportación y verificación. No depende de Android. |
| `Presets.java` | Fuentes y correspondencias públicas revisadas. No contiene listas del usuario. |
| `Network.java` | Descargas con límites y redirecciones acotadas, fuentes de cabecera y caché de guías. |
| `ConfigStore.java` | Perfil JSON y exportación que omite URLs de fuentes personalizadas. |
| `Reports.java` | Informes, catálogo de guías y archivos auxiliares. |
| `ResultProvider.java` | Lectura de archivos de resultado concedida al destinatario de compartir. |
| `MainActivity.java` | Interfaz, preparación en segundo plano dentro de la app, selector de archivos y revisión. |

## Flujo

1. Crear un proyecto privado y guardar el original.
2. Analizar UTF-8 y registros `EXTINF`, conservando sus bloques y opciones.
3. Leer fuentes XMLTV propias de la lista y fuentes activadas, con caché diaria.
4. Aplicar reglas de exclusión, organización y coincidencias EPG conservadoras.
5. Escribir archivos nuevos y volver a leer la M3U para verificar enlaces, opciones y VOD.
6. Guardar informe y perfil, y permitir que Android exporte o comparta el resultado.

## Límites de diseño

La app no conoce los contenidos de una señal de vídeo ni deduce que dos canales sean el mismo solo por parecerse sus nombres. Una asociación automática requiere los criterios implementados y los casos ambiguos se dejan pendientes. Los avisos genéricos se muestran por separado de una guía detallada.

Las guías XMLTV se leen con SAX, descompresión acotada y rechazo de declaraciones de entidades. No se resuelven DTD externos. No se realizan solicitudes a enlaces de vídeo ni a logos durante la preparación.

La interfaz solo mantiene el dispositivo despierto durante el trabajo visible. No instala servicios de actualización periódica ni requiere un PC encendido. Android puede detener un proceso en segundo plano: mantén la app abierta mientras prepara.

El diseño usa azul noche `#0B111B`, tarjetas `#142131`, verde menta `#A5EFD4`, texto `#E6EEF5`, texto secundario `#9CADC1` y ámbar `#EDCF94` para revisión.
