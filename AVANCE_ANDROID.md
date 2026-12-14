# Avance del Proyecto — Cacho Bursátil Android

- **v1.0.0-fase1:** Arquitectura base Kotlin/Compose/Room, GitHub Actions CI/CD, Multi-Cartera, MEP y Cauciones.
- **v2.0.0-fase2:** Operaciones atómicas sin `Result<T>` en Room, Yahoo Finance, Motor Técnico, Ranking/Radar/Alertas y failover Groq ⇄ Nemotron.
- **v3.0.0-completa (Actual):**
  - Regla estricta de caución en vivo: `0,0%` si no hay dato de mercado en los últimos 60 minutos (eliminado cualquier valor por defecto).
  - Corrección visual en pantallas angostas mediante `FlowRow`, `weight(1f)` y truncado limpio (`TextOverflow.Ellipsis`).
  - Comité de 13 Leyendas con filtros (`Todas`, `Value`, `Growth`, `Riesgo`), consenso ponderado, Risk Manager y botón `Detener`.
  - Auditoría Paso 2 en 3 tablas separadas + ejecución atómica en 3 fases + Paso 3 Salubridad dinámica (0–100).
  - Noticias recientes (≤3 días) por RSS + caché Room.
  - Informes PDF nativos (`PdfDocument`) compartibles vía `FileProvider`.
  - Respaldo/Restauración JSON sin claves API y ping opcional de sincronización PC.
  - 4 suites de tests unitarios JVM (`CaucionCalculatorTest`, `FinancialRulesEngineTest`, `TechnicalEngineTest`, `PortfolioAuditEngineTest`).
