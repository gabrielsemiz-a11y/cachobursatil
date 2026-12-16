# Cacho Bursátil Android — Documento de Avance y Traspaso (v4.0.4)

**Última actualización:** 15 de diciembre de 2026  
**Versión actual:** `4.0.4` (`versionCode = 9`)  
**Repositorio GitHub:** `https://github.com/gabrielsemiz-a11y/cachobursatil`  
**Paquete Android:** `com.cachobursatil.android`  
**Dispositivo objetivo:** Neo 3 GT · 12 GB RAM · Fuente grande (`fontScale` alto) · `es-AR` (Mendoza, Argentina)

---

## 1. Reglas Firmes de Producto, Negocio y Seguridad (NO ROMPER)

1. **Lenguaje 100% bursátil en las 4 pestañas principales (`Mercado`, `Carteras`, `Auditoría`, `Análisis`):**
   - Usar únicamente vocabulario financiero argentino (*TNA, MEP, CEDEAR, ON, TIR, paridad, nominales c/100 VN, caución, soporte, resistencia, RSI, liquidez*).
   - **Cero jerga IT** visible al usuario (*prohibido: Paso 1/2/3, RAG, System 1, caché, JSON, SAF, endpoint, HTTP 404, Keystore, fallback, token, API, LLM*). Toda configuración técnica vive bajo `Ajustes`.
2. **Premisas obligatorias de rendimiento real:**
   - **Instrumentos en pesos (ARS):** toda recomendación y cálculo exige intentar **ganarle a la inflación local proyectada** (REM BCRA, con búsqueda de noticias `<= 7 días` para licitaciones y validez semestral para el REM que se actualiza automáticamente ante nuevos reportes).
   - **Instrumentos en dólares / CEDEARs:** exige superar la **inflación de EE.UU.** (~3,7% anual / ~3,5% est.) y ponderar el **ciclo de tasas de la Reserva Federal** (`4,00%–4,25%`, alcista tras suba del 09/12/2026 que comprime valuaciones).
3. **Regla estricta de Caución en vivo (BYMA Open Data):**
   - Solo operaciones reales de BYMA dentro de los **últimos 60 minutos** (`America/Argentina/Buenos_Aires`). Si el mercado está cerrado o el dato es viejo → mostrar `0,0%` · *"Sin dato en vivo (última hora)"* y bloquear la colocación.
   - **Normalización decimal obligatoria (`MarketApiClient.normalizeCaucionTnaPct`):** BYMA suele devolver tasas como fracción decimal (`0.24` = `24,0%`). Si `rawRate < 3.0`, multiplicar por `100.0`.
4. **Fórmula exacta de Renta Fija sobre 100 Nominales (`c/100 VN`) y simulación $ 100.000:**
   - El cobro al vencimiento se calcula sobre los **100 nominales reales** del bono/letra (NUNCA sobre el precio pagado).
   - Con $ 100.000 se calculan los nominales comprados al precio actual de mercado (`100.000 / precio_100VN * 100`), el monto final a cobrar al vencimiento, la TIR completa y la ganancia real frente a la inflación proyectada.
5. **Privacidad y Seguridad:**
   - API keys únicamente en `EncryptedSharedPreferences` (nunca en código, backups ni ZIPs).
   - `allowBackup="false"`, `usesCleartextTraffic="false"`.
   - A la nube (`Groq` / `NVIDIA` / `Gemini` / `OpenRouter`) solo se envían pesos relativos `%` e indicadores públicos, nunca saldos reales en ARS/USD ni datos personales. En OpenRouter enviar siempre `provider: { data_collection: "deny" }`.
   - Sincronización con PC restringida a red local privada RFC1918.
6. **Room + KSP:**
   - Los métodos `@Transaction` en `Daos.kt` DEBEN devolver tipos planos y lanzar excepciones (NUNCA `kotlin.Result<T>`).
7. **Ergonomía Fuente Grande (Neo 3 GT):**
   - `heightIn(min = 48.dp)`, `FlowRow` en filas con badges para evitar cortes (`No conviene a e...`), `autoCorrectEnabled = false` en campos de ticker, `ArDecimalField` con coma/punto, `imePadding()` y `BackHandler`.
8. **Firma Release y CI/CD en GitHub Actions:**
   - **NO pisar** `.github/workflows/build-apk.yml` ni `signingConfigs` en `app/build.gradle.kts` (usa los secretos `CACHO_APP`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
   - Incrementar siempre `versionCode` para que el APK actualice en el lugar sin desinstalar ni perder carteras.
9. **Compuerta de Código:**
   - Nunca modificar código ni empaquetar un nuevo ZIP sin **`Go`** explícito del usuario.

---

## 2. Historial de Versiones (v4.0.0 → v4.0.4)

- **v4.0.0 (`versionCode = 5`):** Base nativa Kotlin + Jetpack Compose + Room + LiteRT-LM 0.16.1 + WorkManager + 4 pestañas + Comité de 13 expertos + PDF.
- **v4.0.1 (`versionCode = 6`):** Sincronización con `main` (build #31), eliminación de botones de compra duplicados en `CarterasScreen`, `autoCorrectEnabled = false`, `Caja de puntas` en vivo, stepper `−/+` con cálculo de total y guardia `exceedsCash`.
- **v4.0.2 (`versionCode = 7`):**
  - `MacroContextEngine.kt`: contexto macro REM + licitaciones con validez temporal (`<= 7 días` subastas / horizonte semestral REM).
  - `FixedIncomeCatalog.kt` + `FixedIncomeEvaluator.kt`: cálculo exacto sobre `100 VN` reales y simulación de $ 100.000.
  - `MercadoScreen.kt`: Radar de Renta Fija y Tasas (`TZXY7`, `TZXO7`, `TXMD8`, `TXMJ9`, `T31Y7`, `TY30P`, `S16A7`, `S31G7`, `AL30`, `YMCQO`).
  - `AnalisisScreen.kt`: limpia tarjeta anterior al iniciar nueva búsqueda, oculta gráfico/RSI en renta fija y etiqueta el respaldo como `"Evaluación cuantitativa"`.
- **v4.0.3 (`versionCode = 8`):**
  - **Análisis progresivo:** publica precio, gráfico, soporte/resistencia, técnicos/renta fija y comité en 1–3 segundos; el consejo personalizado corre en segundo plano con tope de **60 s** (`18 s` por proveedor) y búsqueda paralela de cotizaciones.
  - **`TickerCatalog.kt`:** buscador desplegable en vivo en `Mercado` y `Análisis` (`XLP · ETF de consumo básico EE.UU.`, búsqueda por ticker o rubro) + fix de `+ Especie`.
  - **Fix caución BYMA:** normalización decimal (`0.24 → 24,0%`) y `FlowRow` en badge de oportunidad.
  - **Contexto macro EE.UU.:** inflación EE.UU. + ciclo de tasas de la Fed en `MacroSnapshot`, UI y prompts.
  - Sincronización del arreglo de `keyboardOptions` duplicado en `AnalisisScreen.kt`.
- **v4.0.4 (`versionCode = 9` — Actual):**
  - **Noticias EE.UU. de calidad (`NewsApiClient.kt`):** para CEDEARs suma **Yahoo Finance RSS directo por ticker**, **Google News EE.UU. (`en-US`)** extrayendo el medio real (**CNBC, Benzinga, Zacks, MarketScreener, Reuters, Semafor**), **Investing.com / Google News ES** y búsqueda específica de **geopolítica y sector** (guerras, petróleo, China/chips, aranceles, Fed).
  - **`SituationBriefEngine.kt` + tarjeta visible `"Resumen de situación"`:** genera un mini informe con (1) foto técnica + rango 52 semanas (o estructura 100 VN), (2) actualidad de la empresa y (3) ruido político, guerras y macro. Se muestra en pantalla al usuario y se inyecta al Comité de 13 expertos y al consejo final.
  - **Comité de 13 expertos actualizado (`leyendas_reglas.json` + `CommitteeEngine.kt`):** salen **Philip Fisher** y **John Templeton**; entran **Aswath Damodaran** (*Valuación y narrativa frente a tasas Fed*) y **Terry Smith** (*Calidad compuesta y resiliencia*).
  - **Velocímetro técnico (`TradingViewSpeedometer`):** titulado **"Foto técnica del instante"** con bajada **"Indicadores del momento · Puede cambiar en la rueda"**.
  - **Curva CER 2027 completa (`FixedIncomeCatalog.kt`):** suma `TZXM7` (31/03/2027), `TZXA7` (30/04/2027), `TZX27` (30/06/2027) y `TZXS7` (30/09/2027) junto a `TZXY7` y `TZXO7`.

---

## 3. Mapa Rápido de Arquitectura

- `app/src/main/java/com/cachobursatil/android/data/local/` → `Entities.kt`, `Daos.kt`, `CachoDatabase.kt`, `SecurePrefs.kt`
- `app/src/main/java/com/cachobursatil/android/data/remote/` → `MarketApiClient.kt` (Data912 + BYMA cauciones), `YahooFinanceClient.kt`, `NewsApiClient.kt` (ES + US + Geopolítica), `CloudAiClient.kt` (Groq/NVIDIA/Gemini/OpenRouter + Local failover 60s), `PcSyncClient.kt`, `ConnectionTester.kt`
- `app/src/main/java/com/cachobursatil/android/domain/engine/` →
  - `AnalysisOrchestrator.kt` (carga progresiva + orquestación completa)
  - `SituationBriefEngine.kt` (mini informe técnico + empresa + geopolítica)
  - `CommitteeEngine.kt` (13 expertos incluyendo Damodaran y Terry Smith)
  - `MacroContextEngine.kt` (inflación AR REM + licitaciones + inflación EE.UU. y Fed)
  - `FixedIncomeCatalog.kt` & `FixedIncomeEvaluator.kt` (fórmula 100 VN + simulación $ 100.000 + curva CER 2027)
  - `TickerCatalog.kt` (buscador en vivo por ticker y rubro)
  - `TechnicalEngine.kt` (Wilder RSI14, SMA50/200, soporte/resistencia 20d, rango 52s)
  - `CaucionCalculator.kt`, `PortfolioValuationEngine.kt`, `PortfolioAuditEngine.kt`, `PdfReportGenerator.kt`, `CsvExporter.kt`
- `app/src/main/java/com/cachobursatil/android/ui/screens/` → `MercadoScreen.kt`, `CarterasScreen.kt`, `AuditoriaScreen.kt`, `AnalisisScreen.kt`, `AjustesScreen.kt`
- `app/src/main/java/com/cachobursatil/android/ui/components/` → `FinancialComponents.kt`, `TradeOperationDialog.kt`
- `app/src/main/assets/leyendas_reglas.json` → Reglas y premisas de los 13 expertos (`version: 2`).

---

## 4. Cómo Continuar en un Chat Nuevo

1. Subí este ZIP (`cacho_bursatil_android-v4.0.4.zip`) o este archivo `AVANCE_ANDROID.md` al nuevo chat.
2. Indicá que el proyecto sigue en el repo `gabrielsemiz-a11y/cachobursatil` y que el flujo de compilación es vía **GitHub Actions + Copilot en Chrome** manteniendo intactos `.github/workflows/build-apk.yml` y `signingConfigs`.
3. La próxima versión deberá usar `versionCode = 10` (`versionName = "4.0.5"`).
