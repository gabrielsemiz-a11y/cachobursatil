# AVANCE_ANDROID.md — Cacho Bursátil Android (.apk)

**Versión actual:** **v1.0.0-fase1 (`cacho_bursatil_android-v1.zip`)**  
**Fecha:** 2026-12-09  
**Base funcional:** v22 + novedades v23 (Monitor de Caución en vivo + Comité 13 Leyendas + Privacidad por Diseño)

## Estado por fases

- **[x] Fase 1 · Base compilable + CI/CD + Mercado + Caución en vivo + Privacidad:**
  - Proyecto Gradle Kotlin 2.0.21 + Compose Material 3 oscuro + Room SQLite multi-cartera (9 tablas).
  - Workflow `.github/workflows/build-apk.yml` (JDK 17 + Gradle 8.10.2 + tests JVM + build APK).
  - `SecurePrefsStore` cifrado con Android Keystore + interruptores de privacidad (cero montos reales, bloqueo recolección OpenRouter, modo Solo Local).
  - Pantalla **Mercado** en vivo (`Data912` + `DolarApi` MEP + **Monitor de Caución en Vivo** 1 día / finde largo AR / N días con carga en 1 toque).
  - Pantalla **Carteras** multi-cartera con saldos editables y liquidación atómica de cauciones.
  - Pantalla **Auditoría** con anillo de **Salubridad (0–100)**, selector de **3 niveles de profundidad** y panel preconfigurable de **Criterios de evaluación** con tildes.
  - Pantalla **Análisis** con **Velocímetro Técnico estilo TradingView** nativo en Compose y cero jerga técnica.
  - Pantalla **Ajustes** con carga cifrada de claves y **Diagnóstico de conexiones** (Data912, DolarApi, Groq `max_completion_tokens`, OpenRouter con `data_collection: deny`).
  - Pruebas unitarias JVM (`CaucionCalculatorTest`, `FinancialRulesEngineTest`).
- **[ ] Fase 2:** Operaciones de compra/venta atómicas, catálogo custom, Yahoo Finance técnicos (RSI/SMA/MACD/Bollinger/soportes), Buffett 0–5 (`ETF Core N/A`), Ranking mensual, Radar Top 5, Alertas y export CSV.
- **[ ] Fase 3:** Noticias recientes (3 días) con FTS, Evaluador individual + **Comité de 13 Leyendas** en lotes paralelos (`Groq ⇄ Nemotron` o `.gguf` local) + botón Detener + **Informe PDF nativo**.
- **[ ] Fase 4:** Auditoría Paso 2 completa en 3 tablas separadas + ejecución atómica en 3 fases + Paso 3 Salubridad dinámico + Paso 1 Portafolio inicial.
- **[ ] Fase 5:** Backup/restore SQLite/JSON y puente opcional con `E:\app` en PC.
