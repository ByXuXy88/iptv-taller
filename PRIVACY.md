# Privacidad

IPTV Taller procesa listas M3U en tu dispositivo. No crea una cuenta, no tiene un servidor de procesamiento propio y no integra publicidad ni analítica.

Desde la versión 1.1 el enlace se muestra completo por elección del usuario. El formulario no lo conserva al empezar la preparación ni al guardar su estado. No se incluye en informes, telemetría ni direcciones del navegador. Evita capturarlo o compartirlo. La copia M3U original y las salidas sí conservan los enlaces de reproducción necesarios y deben permanecer privadas.

## Conexiones

La app descarga la lista desde la dirección que indiques y consulta las fuentes EPG configuradas o incluidas en su cabecera. Cada servidor recibe la solicitud y los datos que figuren en esa dirección, incluidos los parámetros de acceso necesarios. Usa HTTPS cuando tu proveedor lo permita: HTTP no cifra la transmisión.

No se reproducen ni comprueban los enlaces de vídeo durante la preparación. Los logos se guardan como referencias en la M3U; el reproductor podrá descargarlos al utilizarla. Abrir un enlace de créditos en el navegador contacta con esa web por tu elección.

## Datos locales

Originales, guías, informes, resultados y perfil se guardan en el almacenamiento privado de la app. Cada preparación crea un proyecto nuevo. Los enlaces pueden incluir contraseñas o identificadores de tu suscripción. En 1.1 el campo de enlace es visible y se vacía al iniciar la preparación.

Si una URL Xtream permite derivar una dirección XMLTV, se conserva esa dirección de guía en un metadato privado del proyecto para reaplicar tus reglas; no se guarda allí la URL original del formulario. Ese metadato no se incluye en informes, perfiles exportados ni ZIP. Las listas preparadas sí incluyen las referencias EPG necesarias para el reproductor y pueden contener sus credenciales.

La app lee el portapapeles únicamente cuando pulsas **Pegar enlace**. No solicita acceso general al almacenamiento, contactos, cámara ni micrófono. La copia automática de Android está desactivada.

## Exportación

Android te permite elegir dónde guardar un archivo o con qué app compartirlo. Si eliges un proveedor de almacenamiento en la nube o una app de terceros, esa copia sale del almacenamiento privado de IPTV Taller por tu acción y queda sujeta al funcionamiento de ese servicio.

Las listas y el ZIP contienen enlaces privados. El perfil exportado omite las direcciones de fuentes personalizadas y las desactiva; los logos manuales sí se conservan y conviene revisarlos antes de compartir el perfil. Los informes no enumeran los enlaces de reproducción.

## Borrado y soporte

Desinstalar la app o borrar sus datos desde Android elimina proyectos, guías y perfil del teléfono. Los archivos que hayas exportado se gestionan aparte en su ubicación. Exporta lo que quieras conservar antes de hacerlo.

Al informar de un problema en GitHub, usa datos de ejemplo y oculta enlaces, contraseñas, direcciones privadas y capturas con datos de tu suscripción. No adjuntes tus listas reales al repositorio ni a las incidencias.
