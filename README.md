# Utilidades (ToolboxApp)

Aplicación Android que reúne herramientas prácticas del teléfono en una sola interfaz, con accesos directos y widgets para las funciones más utilizadas.

## Herramientas
- **Linterna:** control del flash desde la aplicación, widget y mosaico de Ajustes rápidos.
- **Escáner QR y códigos de barras:** lector integrado y acceso directo desde widget.
- **Lupa, brújula y nivel:** utilidades para el día a día.
- **Conversor:** unidades, medidas y bases numéricas.
- **Detector de metales:** lectura orientativa del sensor magnético.
- **Sonómetro:** estimación del nivel de sonido mediante el micrófono, con mínimo, máximo y promedio.
- **NFC Tools:** lectura de etiquetas NFC y escritura de texto NDEF cuando la etiqueta lo permite.
- **Bluetooth Tools:** detección de dispositivos Bluetooth Low Energy y lectura de intensidad de señal.
- **Wi-Fi Tools:** información de la conexión y exploración de redes cercanas según las restricciones de Android.
- **Herramientas para tickets:** captura y lectura asistida de tickets mediante OCR, con revisión de los datos reconocidos.
- **Gestión de imágenes:** revisión y eliminación de imágenes seleccionadas de la galería.

Las mediciones de sensores son orientativas y no sustituyen instrumentos calibrados. La disponibilidad de cada herramienta depende del hardware y de los permisos del teléfono.

## Requisitos y permisos
- Android 8.0 (API 26) o posterior.
- Cámara y flash para linterna y lectura de códigos.
- Micrófono para el sonómetro.
- NFC, Bluetooth y sensores solo para las herramientas correspondientes.
- Los permisos se solicitan cuando se utiliza cada función.

## Descargar e instalar
Versión estable: **1.0.5**. [Descargar desde GitHub Releases](https://github.com/rubenseglop/ToolboxApp/releases). Android puede solicitar permiso para instalar aplicaciones descargadas desde el navegador.

## Widgets
Para añadir un widget, mantén pulsada una zona vacía de la pantalla de inicio, abre **Widgets**, busca **Utilidades** y selecciona el widget disponible. El widget de linterna controla el flash y el del escáner abre el lector.

## Actualizaciones
La aplicación comprueba al abrirse si existe una versión posterior en GitHub Releases. Si hay una actualización, permite descargar el APK y abrir el instalador de Android. La instalación requiere confirmación del usuario.

GitHub Actions compila y publica las APK firmadas. Para cada versión nueva, incrementa versionCode y actualiza versionName en app/build.gradle.kts.

## Firma de publicación
ToolboxApp utiliza el certificado maestro común de las nueve aplicaciones Android. Los secretos de GitHub Actions son SIGNING_KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS y KEY_PASSWORD. La clave privada nunca debe subirse al repositorio ni compartirse públicamente.

## Compilar
Con JDK 17, Android SDK y Gradle:

~~~bash
gradle :app:assembleDebug
~~~

APK de depuración: app/build/outputs/apk/debug/app-debug.apk.

## Licencia

Este proyecto se distribuye bajo la **Apache License 2.0**. Consulta el archivo [LICENSE](LICENSE) para ver el texto completo.

Copyright 2026 rubenseglop.
