# Cacho Bursátil Android (.apk) — Fase 1

App nativa Android en **Kotlin + Jetpack Compose + Room (SQLite)** con compilación automática en **GitHub Actions**, privacidad por diseño y lenguaje 100% orientado al inversor.

## Cómo compilar el APK gratis en GitHub Actions

1. Creá un repositorio privado en GitHub (ej. `cacho-bursatil-android`).
2. Subí el contenido de esta carpeta a la rama `main`.
3. Abrí la pestaña **Actions** → seleccioná **Build Cacho Bursatil Android APK** (corre automáticamente en cada `push` o manualmente con *Run workflow*).
4. Al terminar (2–4 min), descargá el artefacto **`cacho-bursatil-android-v1-debug-apk`** e instalá `app-debug.apk` en tu Android.

## Seguridad

- Ninguna clave API va hardcodeada en el repositorio.
- Todas las credenciales se cargan desde **Ajustes → Configuración avanzada** y se cifran con **Android Keystore (`EncryptedSharedPreferences`)**.
- Por defecto, los futuros análisis en la nube envían **solo porcentajes relativos** (nunca montos reales ni nominales) y activan bloqueo de recolección de datos en OpenRouter.
