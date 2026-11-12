<div align="center">

<img src="docs/images/iptv-taller.svg" alt="IPTV Taller" width="720" />

### Tu lista. Tus reglas. Todas tus pantallas.

Una app gratuita y de código abierto para preparar tus listas IPTV en Android.

Pega tu enlace, aplica tus preferencias y guarda una M3U organizada.

<img src="docs/images/android.svg" alt="Android 8 o posterior" />
<img src="docs/images/version.svg" alt="Versión 1.0" />
<a href="LICENSE"><img src="docs/images/license.svg" alt="Licencia MIT" /></a>

<a href="https://github.com/ByXuXy88/iptv-taller/releases/tag/v1.0.0"><img src="docs/images/download.svg" alt="Descargar IPTV Taller para Android" width="300" /></a>

[Descargar APK](https://github.com/ByXuXy88/iptv-taller/releases/tag/v1.0.0) · [Cómo empezar](#prepara-tu-lista) · [Informar de un problema](https://github.com/ByXuXy88/iptv-taller/issues) · [Contribuir](CONTRIBUTING.md)

**Funciona en el teléfono. Sin PC ni servidor propio.**

</div>

## Así se ve IPTV Taller

| Pega tu enlace | Revisa el resultado |
|:--:|:--:|
| <img src="docs/images/inicio.png" alt="Pantalla de inicio de IPTV Taller con enlace, preferencias y botones verde menta" width="300" /> | <img src="docs/images/resultados.png" alt="Tarjetas de canales, cobertura EPG, pendientes y exportación M3U" width="300" /> |
| Un flujo sencillo con tus reglas guardadas. | Conserva el original y exporta cuando hayas revisado. |

Capturas reales de la app en Android. La pantalla de resultados muestra una prueba local; la APK empieza sin listas, cuentas ni guías descargadas. No se publica ninguna lista del usuario.

## Qué puedes hacer

| Función | Para qué sirve |
|:--|:--|
| 🔗 **Pegar un enlace o abrir una M3U** | Descarga y procesa toda la lista en el teléfono. |
| 🧹 **Limpiar con reglas** | Retira bucles 24 h reconocidos y copias completamente idénticas, si lo eliges. |
| 🗂️ **Ordenar canales y versiones** | Agrupa categorías y coloca juntas las señales de distintas calidades. |
| 🏷️ **Distinguir señales repetidas** | Añade números a los nombres iguales; conserva las alternativas con enlaces diferentes. |
| 📅 **Revisar asociaciones EPG** | Usa identificadores vigentes, correspondencias revisadas y nombres inequívocos. Los casos dudosos quedan pendientes. |
| 🖼️ **Completar logos ausentes** | Utiliza la guía asociada, referencias revisadas o una dirección que confirmes. |
| ⚽ **Preparar una lista de fútbol** | Selecciona señales y alternativas por calidad en una M3U independiente. |
| 🪶 **Exportar solo directos** | Genera una M3U ligera sin el catálogo bajo demanda. |
| 💾 **Conservar y reutilizar** | Guarda el original, un informe y tus reglas para la siguiente renovación. |
| 📤 **Guardar o compartir** | Usa el selector de documentos y el menú de compartir de Android. |

Los enlaces de reproducción, sus credenciales y sus opciones se conservan. El catálogo bajo demanda que decidas mantener se verifica sin editar sus registros.

## Prepara tu lista

1. Descarga **IPTV-Taller-Android-1.0.0.apk** en [Releases](https://github.com/ByXuXy88/iptv-taller/releases/tag/v1.0.0) e instálala. Necesitas Android 8 o posterior.
2. Abre IPTV Taller y pega el enlace M3U que te dé tu proveedor. También puedes seleccionar un archivo UTF-8.
3. Pulsa **Preparar lista** y mantén la app abierta hasta que termine.
4. Revisa las tarjetas y pulsa **Guardar M3U preparada** o **Compartir M3U**.
5. Importa el archivo en tu reproductor una vez. Conserva la lista anterior hasta comprobar el resultado.

Las preferencias quedan guardadas: al renovar puedes pegar el enlace nuevo y aplicar las mismas reglas. Puedes cambiar grupos, fuentes EPG y asociaciones desde la propia app.

> La app no incluye canales ni una suscripción. No reproduce vídeo ni modifica automáticamente IPTV Extreme u otros reproductores.

## Una guía fiable, sin inventar programación

La programación procede de fuentes XMLTV. Se prioriza la guía indicada en la propia lista y se consultan las fuentes activadas en tus preferencias. Las descargas se conservan en caché durante 24 horas; si una fuente falla se intenta su copia local y se informa de su estado.

- **Guía detallada:** la fuente tiene programación vigente que no es un aviso genérico.
- **Programación genérica:** la fuente ofrece textos de relleno o avisos.
- **Pendiente:** no hay una correspondencia fiable o eventos vigentes suficientes.

En **Revisar canales y guías** puedes confirmar una asociación o un logo y volver a aplicar las reglas a la copia guardada. Esa decisión se conserva en tu perfil.

La M3U lleva las fuentes remotas utilizadas en `url-tvg` y `x-tvg-url`. Su detección y descarga automática dependen del reproductor y su configuración. El XML adicional es una **instantánea de hasta tres días**, no una guía que se renueve por sí sola.

## Archivos que puedes guardar

| Archivo | Contenido |
|:--|:--|
| `lista-preparada.m3u` | Lista principal con los cambios confirmados. |
| `lista-directos.m3u` | Solo canales en directo, sin VOD. |
| `lista-original.m3u` | Copia íntegra del origen. |
| `favoritos-futbol.m3u` | Lista independiente de fútbol y alternativas. |
| `guia.xml` | Instantánea XMLTV combinada. |
| `informe.html` / `informe.json` | Cambios, retirados, cobertura y pendientes. |
| `mi-perfil.json` | Reglas reutilizables. Las fuentes personalizadas se exportan desactivadas y sin su URL. |
| `resultado.zip` | Paquete con los archivos anteriores, incluidas tus listas privadas. |

Los favoritos de fútbol son otra M3U: **no son favoritos nativos de IPTV Extreme**. La app no conoce el calendario de partidos ni garantiza en qué canal se emite un encuentro.

## Validación de la versión 1.0

- Compilación Android de distribución firmada y comprobación de `lintVital` sin errores.
- Pruebas del núcleo con datos sintéticos: copias, enlaces, opciones, VOD, alternativas, duplicados, favoritos, grupos, EPG, XML y exportación.
- Prueba física en Android 17 con **578 canales y 56.886 entradas bajo demanda**.
- Preparación en aproximadamente **33 segundos con las guías ya descargadas** en el móvil de prueba. El tiempo depende del dispositivo, la red y las fuentes.
- Descarga por URL comprobada con una lista pública de 285 entradas.
- Guardado real con el selector de Android y cotejo posterior de los 57.464 registros: enlaces y opciones conservados, y VOD intacto.

La cobertura EPG varía con las fuentes y su vigencia; no se garantiza programación para todos los canales. [Detalle de las comprobaciones](docs/VALIDACION.md).

## Privacidad y límites

Los proyectos se procesan y guardan en el almacenamiento privado de la app. No hay cuentas de IPTV Taller ni un servicio al que enviar tus listas. Se contacta con el enlace de origen y las fuentes de guía que hayas configurado. Solo se declara el permiso de Internet; al exportar eliges la ubicación o la app destinataria con Android.

Tus listas y ZIP pueden contener credenciales en los enlaces: guárdalos para ti. Los enlaces HTTP se transmiten sin cifrado. La copia automática de Android está desactivada; desinstalar o borrar los datos elimina los proyectos y el perfil de ese teléfono.

Las imágenes existentes no se comprueban todas por red; se completan los logos ausentes. No se verifican ni reproducen las señales de vídeo. Mantén la app abierta durante una preparación.

[Política de privacidad](PRIVACY.md) · [Instalación y uso](docs/INSTALACION.md)

## Para desarrolladores

<details>
<summary>Compilar, comprobar y distribuir</summary>

Java 17, SDK Android 34, Gradle 8.9 y Android Gradle Plugin 8.5.2. La app usa componentes nativos de Android y no necesita librerías externas en ejecución.

```sh
bash tools/check-core.sh
bash gradlew --no-daemon assembleDebug lintDebug
```

La compilación de pruebas usa una firma de desarrollo. La firma de las APK publicadas se conserva fuera del repositorio. Para una distribución propia, utiliza tu propia clave; una firma distinta no permite actualizar sobre la APK oficial conservando sus datos.

[Guía de compilación y firma](docs/COMPILACION.md) · [Arquitectura y decisiones](docs/ARQUITECTURA.md) · [Cómo contribuir](CONTRIBUTING.md)

</details>

## Inspiración y agradecimientos

Gracias a quienes crean y mantienen herramientas abiertas que ayudan a organizar listas y guías:

- **[Dispatcharr](https://github.com/Dispatcharr/Dispatcharr)** — OkinawaBoss y colaboradores del proyecto, por sus ideas de gestión de canales, EPG y perfiles de salida.
- **[m3u-editor](https://github.com/m3ue/m3u-editor)** — m3ue y colaboradores, por su enfoque de edición y revisión de listas y fuentes XMLTV.
- **[IPTVMaster](https://github.com/Macstered/IPTVMaster)** — Macstered y colaboradores, por sus ideas de reglas persistentes, revisión conservadora y salidas separadas de contenido en directo.

La interfaz y el motor de IPTV Taller se han desarrollado de forma propia. **No se ha incorporado código ni recursos visuales de esos tres proyectos**: se agradecen sus ideas, sin atribuirnos su trabajo ni presentarnos como una versión oficial de sus apps.

También gracias a **davidmuma**, **Matt Huisman**, **TDTChannels**, **EPG Spain**, **Open EPG** y a los autores de las referencias públicas de logos. Los datos y las imágenes pertenecen a sus respectivos titulares.

[Créditos completos](CREDITOS.md) · [Avisos de terceros](THIRD_PARTY_NOTICES.md) · [Licencia MIT](LICENSE)

IPTV Taller es independiente y no está afiliada con IPTV Extreme Pro ni CleanYourTV.
