# AVANCE_ANDROID.md — Cacho Bursátil Android (.apk)

**Versión actual:** **v2.0.0-fase2 (`cacho_bursatil_android-v2.zip`)**
**Fecha:** 2026-12-13

## Estado por fases

- **[x] Fase 1 · Base compilable + CI/CD + Mercado + Caución en vivo + Privacidad:** Compilado y probado (inc. fix `@Transaction` de Room sin `Result<T>`).
- **[x] Fase 2 · Operaciones de Cartera + Técnicos Yahoo Finance + Ranking/Radar/Alertas + Evaluador IA Cloud:**
  - `executeTradeAtomic` en Room (rollback automático), 3 grupos de tenencias y exportación CSV.
  - `YahooFinanceClient` + `TechnicalEngine` (RSI14, SMA50/200, MACD, Bollinger, soporte 20d, Buffett 0–5 / `ETF Core N/A`, Velocímetro Técnico).
  - Sub-pestañas **Ranking 30d**, **Radar Top 5** (`+ Alerta soporte`) y **Alertas (`EN ZONA`)** en Mercado.
  - `CloudAiClient` cancelable (`Groq max_completion_tokens ⇄ Nemotron OpenRouter`) con privacidad de solo porcentajes + `data_collection: deny` + botón **Detener** en Análisis.
  - Tests unitarios JVM ampliados (`CaucionCalculatorTest`, `FinancialRulesEngineTest`, `TechnicalEngineTest`).
- **[ ] Fase 3:** Comité de 13 Leyendas en lotes paralelos + Informe PDF nativo + Noticias recientes (≤3 días) con FTS.
- **[ ] Fase 4:** Auditoría Paso 2 completa en 3 tablas separadas + ejecución atómica en 3 fases + Paso 3 Salubridad dinámico + Paso 1 Portafolio inicial.
- **[ ] Fase 5:** Backup/restore SQLite/JSON y puente opcional con PC.
