# Avance del Proyecto — Cacho Bursátil Android

- **v1.0.0-fase1:** Base Kotlin/Compose/Room, CI/CD, Multi-Cartera, MEP y Cauciones.
- **v2.0.0-fase2:** Operaciones atómicas sin `Result<T>` en Room, Yahoo Finance, Motor Técnico, Ranking/Radar/Alertas y failover Groq ⇄ Nemotron.
- **v3.0.0 / v3.0.1-fix:** Regla estricta `0,0%` en caución sin dato de la última hora, Comité 13 Leyendas, Paso 2/3, PDF, Backup JSON y corrección de escapes Kotlin en `NewsApiClient`, `CloudAiClient` y `CommitteeEngine`.
- **v3.1.0 (Actual):**
  - **Orquestador paralelo (`AnalysisOrchestrator`):** Flujo en 4 etapas cancelables (Datos en paralelo → Especialistas + Comité → Risk Manager → Conclusión Final) + `Semaphore(3)` y timeout `120s` en `CloudAiClient`.
  - **Auditoría Paso 2 en lotes paralelos** con barra inferior fija (`Ejecutar 3 Fases` + `Detener`).
  - **Alineación completa al prototipo visual y `ui-cacho-bursatil-android`:** Tokens `#21262D`, radios `16.dp`, chips pill `CircleShape`, Tarjeta Hero de Patrimonio en Carteras, bloques por clase de activo, anillo circular de Salubridad, gráfico nativo con SMA50/SMA200 + `Ampliar` y velocímetro TradingView con etiquetas alrededor del arco.
  - **5 suites de tests JVM:** `CaucionCalculatorTest`, `FinancialRulesEngineTest`, `TechnicalEngineTest`, `PortfolioAuditEngineTest`, `OrchestratorTest`.
