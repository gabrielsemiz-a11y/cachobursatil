# Cacho Bursátil Android (v3.0.0-completa)

Aplicación Android nativa (Kotlin + Jetpack Compose + Room SQLite) con paridad completa de mercado argentino, multi-cartera, auditoría Paso 2/Paso 3, Comité de 13 Leyendas, Noticias recientes (≤3 días), informes PDF nativos y privacidad estricta.

## Funcionalidades principales
- **Mercado y Caución en Vivo:** Cotizaciones en vivo (Data912), Dólar MEP (DolarApi), Ranking mensual de CEDEARs, Radar Top 5, Alertas de precio (`EN ZONA`) y Monitor de Caución con regla estricta: **si no hay dato en vivo de la última hora muestra `0,0%`**, nunca una tasa inventada.
- **Multi-Cartera Offline-First:** Saldos ARS/USD, operaciones atómicas (Compra/Venta con normalización 1/100 VN en renta fija), Cauciones 1-tap y liquidación, Paso 1 (propuesta inicial) y exportación CSV.
- **Auditoría Paso 2 (3 tablas + 3 fases) y Paso 3 (Salubridad 0–100):** Renta Variable, Bonos/Letras (sin P&L% engañoso) y ONs (alerta Paridad >104% bajo Dumrauf/IAMC), ejecución atómica en 3 fases y diagnóstico de salubridad en 4 ejes.
- **Análisis, Comité de 13 Leyendas, Noticias ≤3d y PDF:** Velocímetro técnico estilo TradingView, métricas Yahoo Finance, Comité de 13 Leyendas en lotes paralelos cancelables con consenso ponderado + tope Risk Manager, exportación PDF vía `FileProvider` y botón `Detener` siempre visible.
- **Privacidad y Ajustes:** Claves cifradas en Android Keystore, envío solo de porcentajes relativos, bloqueo de recolección en OpenRouter, modo solo local y respaldo/restauración JSON (sin claves).

## Compilación automática (GitHub Actions)
Al subir este código a `main`, el workflow `.github/workflows/build-apk.yml` ejecuta `gradle testDebugUnitTest` y `gradle assembleDebug`, publicando el artefacto `cacho-bursatil-android-v3-completa-apk`.
