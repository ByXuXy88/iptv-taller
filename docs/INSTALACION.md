# Instalar y usar

Descarga `IPTV-Taller-Android-1.0.0.apk` desde la versión oficial de este repositorio. Instálala en Android 8 o posterior. Las actualizaciones oficiales conservan paquete y firma: instala encima cuando corresponda y exporta una copia antes de desinstalar o borrar datos.

## Preparar al renovar

Pega el enlace M3U de tu proveedor y pulsa **Preparar lista**. Si tienes un archivo, selecciónalo primero y luego pulsa preparar. Mantén la app abierta hasta ver el resultado.

En la actualización 1.1 el campo se ve completo: no hay máscara ni botón para mostrarlo. El enlace se elimina del campo al iniciar y no se guarda en el estado del formulario, los informes ni el perfil. La app realiza directamente la descarga y las consultas EPG necesarias, incluidas las fuentes de cabecera y XMLTV en enlaces Xtream compatibles; no necesita una importación previa en otro reproductor.

Si aparece un error de certificado, usa una URL válida del proveedor o importa un archivo. La app mantiene la validación HTTPS. Si falla una guía, intenta su última copia válida y lo indica en el resultado.

Las reglas iniciales conservan todos los grupos y el VOD. Puedes ajustarlas desde **Personalizar reglas**. No existe un filtro especial para Madrid o Castilla y León ni se añaden canales regionales automáticamente.

En **Fuentes EPG y perfiles** puedes editar las direcciones, desactivar fuentes o importar un perfil JSON. Las guías incluidas en la cabecera de la lista se consultan primero.

## Revisar y guardar

Toca las tarjetas de cobertura o **Revisar canales y guías** para buscar un canal y consultar la asociación. Una guía genérica no se cuenta como programación detallada. Si confirmas una asociación o logo, vuelve a aplicar las reglas a la copia guardada para generar un resultado nuevo.

Pulsa **Guardar M3U preparada** y elige una ubicación en Android. Después importa ese archivo una vez en tu reproductor, conservando la lista anterior hasta comprobarlo. Compartir abre el selector de apps de Android; no importa ni sustituye una lista automáticamente.

Desde **Informe, favoritos y copia original** puedes guardar la salida de solo directos, la copia íntegra, los favoritos de fútbol, el informe, XMLTV, el perfil o el ZIP completo.

## Qué depende del reproductor

**Guardar M3U completa**, **Guardar directos** y **Guardar favoritos** generan archivos independientes. **Abrir IPTV Extreme Pro** muestra el paso comprobado: **Listas → Añadir lista → Fichero o enlace a la lista**, y permite abrir la aplicación. En IPTV Extreme Pro 133.0, enviar una URI Android con permiso temporal solo abrió la lista activa; no importó el archivo. El menú general de compartir conserva el permiso temporal de lectura para las apps compatibles. Los favoritos se mantienen como M3U independiente.

**Abrir portal oficial** abre únicamente [iptvextreme.eu](https://www.iptvextreme.eu/). En **Añadir lista**, utiliza la MAC mostrada por el reproductor del dispositivo de destino, nombre y URL de la M3U preparada. El usuario confirma el envío. **Upload Complete Backup** es otra función y no importa un archivo M3U.

Una URL preparada requiere alojamiento privado compatible con el reproductor y una comprobación de descarga del archivo generado. No se ha configurado un destino de alojamiento. La URL del proveedor sigue correspondiendo al original; no sirve como URL de salida. La app permite completar el flujo por archivo sin servicios públicos de subida, proxies ni direcciones locales presentadas como enlaces remotos.

Las referencias EPG de la cabecera deben ser reconocidas por el reproductor y sus ajustes. Si no se descargan automáticamente, configura las fuentes una vez allí. El archivo XML adicional es una instantánea de hasta tres días, no un servicio de actualización.

Los favoritos de fútbol son una M3U independiente. La app no genera la copia de configuración propia de IPTV Extreme ni sus favoritos nativos. Tampoco cambia ajustes en los televisores.

## Copias y privacidad

Cada preparación guarda un proyecto nuevo en la app. El ZIP contiene tus listas y sus enlaces privados. El perfil exportado desactiva fuentes personalizadas y omite sus URLs; reintrodúcelas en el otro dispositivo. Revisa también cualquier logo manual antes de compartir el perfil.

Consulta [Privacidad](../PRIVACY.md). No publiques listas, cachés ni claves al pedir ayuda.
