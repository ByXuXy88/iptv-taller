<div align="center">

<img src="docs/images/iptv-taller.svg" alt="IPTV Taller" width="720" />

### Tu lista. Tus reglas. Todas tus pantallas.

Una app gratuita y de código abierto para preparar tus listas IPTV en Android.

Pega tu enlace, aplica tus preferencias y guarda una M3U organizada.

<img src="docs/images/android.svg" alt="Android 8 o posterior" />
<img src="docs/images/version.svg" alt="Versión 1.1.0 en revisión" />
<a href="LICENSE"><img src="docs/images/license.svg" alt="Licencia MIT" /></a>

<a href="https://github.com/ByXuXy88/iptv-taller/releases/tag/v1.0.0"><img src="docs/images/download.svg" alt="Descargar la versión estable 1.0.0 para Android" width="300" /></a>

[APK estable 1.0.0](https://github.com/ByXuXy88/iptv-taller/releases/tag/v1.0.0) · [1.1.0 en revisión (PR #1)](https://github.com/ByXuXy88/iptv-taller/pull/1) · [Cómo empezar](#prepara-tu-lista) · [Informar de un problema](https://github.com/ByXuXy88/iptv-taller/issues) · [Contribuir](CONTRIBUTING.md)

**Funciona en el teléfono. Sin PC ni servidor propio.**

</div>

## Así se ve IPTV Taller

| Pega tu enlace | Revisa el resultado |
|:--:|:--:|
| <img src="docs/images/inicio.png" alt="Pantalla de inicio de IPTV Taller con enlace, preferencias y botones verde menta" width="300" /> | <img src="docs/images/resultados.png" alt="Tarjetas de canales, cobertura EPG, pendientes y exportación M3U" width="300" /> |
| Un flujo sencillo con tus reglas guardadas. | Conserva el original y exporta cuando hayas revisado. |

Capturas de la versión estable 1.0.0 en Android con un resultado de prueba local. Una instalación nueva empieza sin listas, cuentas ni guías descargadas.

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

1. Instala la versión estable 1.0.0 de Releases en Android 8 o posterior. El flujo siguiente describe la versión 1.1.0, disponible para revisión en el PR #1.
2. Pega el enlace de tu proveedor en el único campo visible o selecciona un archivo M3U en UTF-8. Al iniciar la preparación, el enlace se borra del campo y queda fuera del estado guardado del formulario.
3. Pulsa **Preparar lista** y mantén la app abierta hasta que termine. Si pulsas **Cancelar preparación** o falla la operación, se conserva el último resultado correcto.
4. Revisa las tarjetas y guarda la M3U completa, la de directos o la de favoritos. También puedes compartir la lista completa desde Android.
5. Importa el archivo en tu reproductor. Conserva la lista anterior hasta comprobar el resultado.

Las preferencias quedan guardadas: al renovar puedes pegar el enlace nuevo y aplicar las mismas reglas. Puedes cambiar grupos, fuentes EPG y asociaciones desde la propia app.

La app prepara listas que aportas tú. La versión 1.1.0 usa el paquete `es.xuxym.iptvtaller` y el código de versión 3. La actualización con la firma oficial sobre 1.0.0 conserva los datos y las preferencias.

## Usar la lista en IPTV Extreme Pro

Guarda la M3U completa o la de directos y pulsa **Abrir IPTV Extreme Pro**. El botón muestra los pasos y permite abrir el reproductor. En IPTV Extreme Pro, ve a **Listas → Añadir lista → Fichero o enlace a la lista**, selecciona el archivo y ponle un nombre nuevo. En la versión 133, intentar abrir directamente una M3U desde Android llevó a la lista que ya estaba activa.

**Abrir portal oficial** abre la web pública. Para añadir una lista desde allí, confirma tú la MAC que muestra el reproductor, el nombre y la URL de la M3U preparada. Esa URL requiere alojar el archivo exportado en un servicio accesible para el reproductor. IPTV Taller carece de alojamiento integrado. [Portal de IPTV Extreme](https://www.iptvextreme.eu/).

## Una guía fiable, sin inventar programación

La programación procede de fuentes XMLTV. Se prioriza la guía indicada en la propia lista y se consultan las fuentes activadas en tus preferencias. La app reutiliza la caché durante 24 horas. Si falla una actualización, usa la última copia local válida de esa fuente cuando está disponible e indica su estado. Las conexiones HTTPS mantienen la validación del certificado.

- **Guía detallada:** la fuente tiene programación vigente que no es un aviso genérico.
- **Programación genérica:** la fuente ofrece textos de relleno o avisos.
- **Pendiente:** no hay una correspondencia fiable o eventos vigentes suficientes.

En **Revisar canales y guías** puedes confirmar una asociación o un logo y volver a aplicar las reglas a la copia guardada. Esa decisión se conserva en tu perfil.

La M3U lleva las fuentes remotas utilizadas en `url-tvg` y `x-tvg-url`. Su detección y descarga automática dependen del reproductor y su configuración. El XML adicional guarda una **instantánea de hasta tres días**.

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

Los favoritos de fútbol se exportan como M3U independiente para añadirla como lista en el reproductor. La app no gestiona los favoritos nativos de IPTV Extreme ni el calendario de partidos.

## Validación de la versión 1.1.0

- En Android 17 se procesaron **278.192 registros y 67.849.417 bytes**. Se conservaron 3.971 directos y 273.931 entradas bajo demanda (55.354 de películas y 218.577 de series).
- Se completaron 96 logos. La prueba obtuvo 419 directos con guía detallada, 32 con programación genérica y 3.520 pendientes. La lista independiente de fútbol incluyó 55 entradas.
- La prueba sintética procesó 278.192 registros y 75.780.243 bytes con un límite de 96 MiB de memoria de Java. Pasaron las suites Core, Streaming, Network y Guide y el lint de Android.

Las salidas completa, ligera y de fútbol se abrieron como listas nuevas en IPTV Extreme Pro 133.0, conservando las anteriores. La cobertura EPG varía con las fuentes y su vigencia. [Pruebas, resultados y límites](docs/VALIDACION.md).

## Privacidad y límites

Los proyectos se procesan y guardan en el almacenamiento privado de la app. No hay cuentas de IPTV Taller ni un servicio al que enviar tus listas. Se contacta con el enlace de origen y las fuentes de guía que hayas configurado. Solo se declara el permiso de Internet; al exportar eliges la ubicación o la app destinataria con Android.

Tus listas y ZIP pueden contener credenciales en los enlaces: guárdalos para ti. Los enlaces HTTP se transmiten sin cifrado. La copia automática de Android está desactivada; desinstalar o borrar los datos elimina los proyectos y el perfil de ese teléfono.

La versión 1.1.0 procesa el catálogo, las guías y los informes de forma incremental. Admite hasta 100 MiB por M3U de entrada o salida, 25.000 directos y tres minutos por transferencia de la lista. La app completa logos ausentes y conserva las referencias existentes.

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
