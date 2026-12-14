# Cacho Bursátil Android (v3.1.0)

Aplicación Android nativa (Kotlin + Jetpack Compose + Room SQLite) alineada al sistema de diseño Material 3 oscuro y equipada con Orquestador paralelo de agentes, Comité de 13 Leyendas, Auditoría Paso 2/3, Noticias recientes (≤3 días), informes PDF nativos y privacidad estricta.

## Novedades v3.1.0
- **Orquestador paralelo (`AnalysisOrchestrator`) + `Semaphore(3)`:** Descarga precios y noticias en paralelo, coordina Veredicto + Comité de 13 Leyendas con freno por profundidad y genera una **Conclusión Final** unificada del Director de Inversiones con `Detener` siempre visible.
- **UI 100% alineada al prototipo aprobado:**
  - **Mercado:** Píldoras fijas `MEP` y `Caución TNA` (`0,0%` sin dato en vivo de la última hora), barra de chips unificada (`CEDEARs`, `Acciones`, `Bonos`, `Letras`, `ONs`, `Radar Top 5`, `Alertas`) y badge `EN ZONA` integrado.
  - **Carteras:** Tarjeta Hero de Patrimonio Total (ARS/USD), chips de efectivo disponible, bloques separados por clase de activo y tarjeta verde de Caución con `Liquidar`.
  - **Auditoría:** Anillo circular `Salubridad (0-100)` + 4 barras horizontales y barra inferior fija (`Ejecutar 3 Fases` + `Detener`).
  - **Análisis:** Gráfico nativo de precio con medias `SMA50/SMA200` y botón `Ampliar`, chips compactos `Buffett/RSI/Fink`, velocímetro TradingView con etiquetas rodeando el arco y Conclusión Final.
