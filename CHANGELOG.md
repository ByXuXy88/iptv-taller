# Cambios

## 1.1.0 · Listas grandes y entrega al reproductor

- Lectura, escritura y verificación incremental: solo los directos necesarios para ordenar y cruzar la guía se conservan como registros en memoria.
- Catálogo de películas y series procesado por bloques; eventos XMLTV en archivos temporales y metadatos EPG con presupuesto acumulado.
- Informes escritos de forma incremental y vistas de revisión acotadas.
- Un único campo URL visible y efímero, sin máscara ni control de mostrar/ocultar; continúa disponible el selector M3U.
- Transferencias con límites, plazo total, cancelación, verificación HTTPS y conservación de la caché EPG válida.
- Salidas completa, de directos y de favoritos, guardado y lectura temporal mediante intents Android.
- Acceso al portal oficial sin parámetros privados e instrucciones de alojamiento privado para una futura URL de salida.
- Conserva el paquete, la firma y el formato de perfiles y proyectos de la versión anterior.

## 1.0 · Primera versión Android

- Preparación local desde un enlace o archivo M3U UTF-8.
- Copia íntegra del original, reglas guardadas y comprobación de enlaces y VOD.
- Limpieza opcional de bucles reconocidos y copias idénticas.
- Organización de categorías y versiones de calidad, con nombres diferenciados para señales repetidas.
- Asociaciones EPG conservadoras, revisión manual y logos ausentes.
- Lista de fútbol independiente y salida ligera de solo directos.
- Informes, perfil reutilizable y paquete ZIP.
- Selector de archivos y menú de compartir de Android.
- Interfaz azul noche y verde menta, con tarjetas de cobertura EPG.
- Validación física en Android 17 y pruebas del núcleo con datos sintéticos.
