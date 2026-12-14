# Cacho Bursátil Android (.apk) — Fase 2

App nativa Android en **Kotlin + Jetpack Compose + Room (SQLite)** con compilación automática en **GitHub Actions**, Evaluador IA con failover automático (`Groq ⇄ Nemotron`), privacidad por diseño (cero montos reales hacia la nube) y lenguaje 100% orientado al inversor.

## Novedades Fase 2 (v2.0.0-fase2)

- **Operaciones atómicas en Carteras:** Compra/Venta con arancel editable, 3 bloques separados (Renta Variable · Soberanos/Letras · ONs con alerta Paridad >104%) y exportación CSV.
- **Motor Técnico y Fundamental (Yahoo Finance + Kotlin):** RSI(14), SMA50/200, MACD, Bollinger, soporte 20d, rango 52s, Buffett 0–5 (`ETF Core N/A`) y Velocímetro Técnico real.
- **Ranking mensual CEDEARs, Radar Top 5 y Alertas (`EN ZONA`)** en Mercado.
- **Evaluador IA operativo en pestaña Análisis:** failover automático `Groq (max_completion_tokens) ⇄ Nemotron (OpenRouter)` con botón **Detener** instantáneo y candado de privacidad de solo porcentajes.
