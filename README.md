# OpenEmulator

Aplicación Android nativa desarrollada en Kotlin.

## Compilar

Requisitos: JDK 17 y Gradle compatible con la configuración del proyecto.

Para generar el APK debug:

```bash
gradle assembleDebug
```

El APK se genera en:

`app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions

El workflow **Android APK** compila automáticamente el proyecto al hacer push a
`main` y también puede ejecutarse manualmente desde la pestaña Actions.
El APK generado queda publicado como artefacto descargable durante 30 días.
