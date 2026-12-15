# Cacho Bursátil Android — v4.0.0

Aplicación nativa Android (**Kotlin + Jetpack Compose + Room SQLite + LiteRT-LM + WorkManager**) para el seguimiento de carteras argentinas (CEDEARs, Acciones, Bonos, Letras, Obligaciones Negociables y Cauciones BYMA en vivo), auditoría por horizonte e inteligencia artificial local o en la nube con privacidad estricta.

## Novedades clave de v4.0.0

- **Lenguaje 100% bursátil en las 4 pestañas principales** (`Mercado`, `Carteras`, `Auditoría`, `Análisis`): terminología de mercado real (TNA, MEP, CEDEAR, ON, TIR, paridad, nominales c/100 VN, caución, soporte/resistencia, RSI) sin jerga informática ni etiquetas de pasos internos.
- **Cauciones BYMA estrictamente en vivo**: consulta directa a BYMA Open Data ponderada por volumen y validada contra operaciones reales de los **últimos 60 minutos** (hora Argentina). Si el mercado está cerrado o el dato está vencido, muestra `0,0% · Sin dato en vivo (última hora)` y bloquea la colocación. Cuando hay tasa en vivo, calcula interés neto, arancel y semáforo de oportunidad.
- **Carteras con selector visible de horizonte y decisión integrada**: selector directo `Corto / Mediano / Largo plazo`, valuación exacta en ARS y USD (sin inventar MEP), escala `c/100 VN` para renta fija, liquidación automática de cauciones vencidas, y bloque inferior para evaluar y decidir **Comprar / Vender** en la misma pantalla sin cambiar de pestaña.
- **Renta Fija y Obligaciones Negociables afinadas**: evaluación de LECAP/BONCAP (TEM vs. inflación esperada), CER (tasa real), Soberanos USD y ONs (paridad <100% / 100–103,9% / ≥104%, TIR USD, cupón, Bullet vs. Amortizable, Ley NY vs. Ley Arg. y calce de vencimiento contra el horizonte).
- **IA Local en el teléfono + 4 proveedores nube en un solo desplegable**:
  - **IA Local (`LiteRT-LM 0.16.1`)**: descarga directa en segundo plano (`WorkManager`) de **Qwen3 0.6B** (328 MB), **Qwen3 1.7B** (~1,1 GB, recomendado) o **Qwen3.5 4B** (2,57 GB), más importación de archivos `.litertlm`.
  - **Proveedores nube**: **Groq**, **NVIDIA**, **Gemini** y **OpenRouter**, con botón **Probar y cargar modelos gratis** que valida la clave y arma el menú desplegable de modelos disponibles sin errores de tipeo.
- **5 Premisas de Inversión + Comité de 13 Leyendas**: base compacta en `assets/leyendas_reglas.json` integrada con noticias recientes y veredicto unificado.
- **Seguridad y privacidad**: claves guardadas exclusivamente en almacenamiento cifrado del dispositivo (`EncryptedSharedPreferences` + Android Keystore), `allowBackup="false"`, `usesCleartextTraffic="false"`, envíos a la nube solo con porcentajes relativos (nunca saldos reales), `data_collection: "deny"` forzado en OpenRouter, respaldos nativos sin claves privadas y sincronización LAN restringida a redes privadas.

## Compilación en GitHub Actions

El proyecto incluye `.github/workflows/build-apk.yml` configurado con:
- **AGP 8.7.3** · **Kotlin 2.2.10** · **KSP 2.2.10-2.0.2** · **Room 2.7.1** · **LiteRT-LM 0.16.1** · **WorkManager 2.9.1** · **Compose BOM 2024.12.01**.
- Ejecución automática de pruebas unitarias (`./gradlew testDebugUnitTest`) y generación del APK debug (`./gradlew assembleDebug`).
