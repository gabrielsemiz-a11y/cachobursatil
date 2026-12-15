# Avance Android — Cacho Bursátil v4.0.0

Fecha: 2026-12-14

## Resumen de hitos completados

1. **Auditoría en doble pasada de las 5 pantallas (v3.1.0 → v4.0.0)**:
   - Revisión técnica, contable, de seguridad y de ergonomía en letra grande (`fontScale` alto en Neo 3 GT, 12 GB RAM, `es-AR`).
2. **Base de datos y motores financieros (Ola 1)**:
   - Esquema Room v2 con clave compuesta `(portfolio_id, ticker, moneda)`, soporte `escalaVn`, campos de renta fija/ON y `ForeignKey CASCADE`.
   - Operaciones atómicas sin `Result<T>` en `@Transaction` (compatible con Room + KSP).
   - Evaluadores dedicados: `CaucionCalculator`, `FixedIncomeEvaluator`, `PortfolioHorizonPolicy`, `PortfolioValuationEngine`, `PortfolioAuditEngine`, `TechnicalEngine` (Wilder RSI + curvas reales SMA50/200), `CommitteeEngine` (13 leyendas + 5 premisas resumidas) y `AnalysisOrchestrator`.
3. **Interfaz Material 3 oscura para las 5 pantallas (Ola 2)**:
   - `MercadoScreen`, `CarterasScreen`, `AuditoriaScreen`, `AnalisisScreen`, `AjustesScreen` y `CachoApp` con `BackHandler` y lanzadores nativos de archivos.
4. **QA estático y pruebas unitarias (Ola 3)**:
   - Suite JVM `CachoV4EngineTests.kt` (parseo `es-AR`, frescura BYMA 60 min, semáforo de caución, LECAP/ON, escala `c/100 VN`, SMA/RSI y filtro LAN privado).
   - Auditoría estática aprobada con 0 errores de imports, 0 `OptIn` faltantes, 0 `@Transaction` inválidos y 0 jerga informática en las 4 pantallas principales.
