# Contribuir

Gracias por ayudar a mejorar IPTV Taller.

1. Abre una incidencia para describir el problema o la mejora y su efecto en el uso de la app.
2. Usa una rama propia y mantén el cambio acotado.
3. Ejecuta `bash tools/check-core.sh` y compila con `bash gradlew --no-daemon assembleDebug lintDebug`.
4. Describe el cambio, cómo se ha comprobado y cualquier límite relevante en la solicitud de cambios.

No adjuntes listas comerciales, enlaces privados, tokens, contraseñas, claves de firma, cachés descargadas ni informes del usuario. Usa `https://example.invalid/` en los ejemplos. Los eventos EPG de prueba deben estar identificados como datos sintéticos.

Las reparaciones automáticas deben ser conservadoras: una coincidencia ambigua se muestra como pendiente. No inventes programación ni sustituyas señales por suposiciones. Conserva enlaces y opciones de reproducción y respeta los registros VOD que se mantengan.

Incluye atribución y licencia cuando incorpores código o recursos externos. Las ideas de los proyectos de referencia están agradecidas en el README; eso no autoriza a reutilizar su código ignorando su licencia.

La clave de firma de las versiones oficiales no se comparte. Las compilaciones de desarrollo tienen una firma distinta y se prueban en un emulador o dispositivo de pruebas.
