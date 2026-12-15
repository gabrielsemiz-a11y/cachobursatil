package com.cachobursatil.android.domain.engine

data class HorizonIdeaItem(
    val ticker: String,
    val assetType: String,
    val currency: String,
    val targetWeightPct: Int,
    val rationale: String,
    val isCaucion: Boolean = false
)

data class HorizonPolicy(
    val code: String,
    val label: String,
    val subtitle: String,
    val rvTargetRange: IntRange,
    val rfTargetRange: IntRange,
    val cashMaxPct: Double,
    val maxSingleAssetPct: Double,
    val requireCoreEtf: Boolean,
    val ideas: List<HorizonIdeaItem>
)

object PortfolioHorizonPolicy {

    val CORTO = HorizonPolicy(
        code = "CORTO_PLAZO",
        label = "Corto plazo",
        subtitle = "Hasta 1 año · Prioriza liquidez, caución y tasa en pesos/USD corta",
        rvTargetRange = 0..15,
        rfTargetRange = 55..85,
        cashMaxPct = 35.0,
        maxSingleAssetPct = 20.0,
        requireCoreEtf = false,
        ideas = listOf(
            HorizonIdeaItem("CAUCION", "CAUCION", "ARS", 30, "Pesos trabajando a tasa diaria real en BYMA", isCaucion = true),
            HorizonIdeaItem("S30J6", "LETRA", "ARS", 35, "Letra tasa fija corta para ganarle a la inflación"),
            HorizonIdeaItem("TX26", "BONO", "ARS", 20, "Cobertura directa contra inflación (CER)"),
            HorizonIdeaItem("YMCQO", "ON", "USD", 15, "Obligación Negociable en dólares de YPF")
        )
    )

    val MEDIANO = HorizonPolicy(
        code = "MEDIANO_PLAZO",
        label = "Mediano plazo",
        subtitle = "1 a 3 años · Equilibrio entre renta en dólares y crecimiento",
        rvTargetRange = 30..55,
        rfTargetRange = 35..60,
        cashMaxPct = 18.0,
        maxSingleAssetPct = 15.0,
        requireCoreEtf = true,
        ideas = listOf(
            HorizonIdeaItem("SPY", "CEDEAR", "ARS", 25, "Índice S&P 500: base diversificada de EE. UU."),
            HorizonIdeaItem("QQQ", "CEDEAR", "ARS", 15, "Tecnológicas líderes de EE. UU."),
            HorizonIdeaItem("AL30", "BONO", "USD", 20, "Bono soberano en dólares"),
            HorizonIdeaItem("YMCQO", "ON", "USD", 20, "Obligación Negociable corporativa en dólares"),
            HorizonIdeaItem("TX26", "BONO", "ARS", 10, "Bono CER contra inflación"),
            HorizonIdeaItem("CAUCION", "CAUCION", "ARS", 10, "Liquidez rindiendo tasa diaria", isCaucion = true)
        )
    )

    val LARGO = HorizonPolicy(
        code = "LARGO_PLAZO",
        label = "Largo plazo",
        subtitle = "Más de 3 años · Crecimiento compuesto y cobertura en dólares",
        rvTargetRange = 60..85,
        rfTargetRange = 10..35,
        cashMaxPct = 12.0,
        maxSingleAssetPct = 15.0,
        requireCoreEtf = true,
        ideas = listOf(
            HorizonIdeaItem("SPY", "CEDEAR", "ARS", 30, "Índice S&P 500: base diversificada global"),
            HorizonIdeaItem("QQQ", "CEDEAR", "ARS", 15, "Empresas líderes en innovación y tecnología"),
            HorizonIdeaItem("MSFT", "CEDEAR", "ARS", 12, "Software empresarial, nube e inteligencia artificial"),
            HorizonIdeaItem("MELI", "CEDEAR", "ARS", 10, "Comercio electrónico y pagos en Latinoamérica"),
            HorizonIdeaItem("BRK.B", "CEDEAR", "ARS", 8, "Holding defensivo diversificado"),
            HorizonIdeaItem("AL30", "BONO", "USD", 10, "Renta fija soberana en dólares"),
            HorizonIdeaItem("YMCQO", "ON", "USD", 10, "Renta corporativa en dólares"),
            HorizonIdeaItem("CAUCION", "CAUCION", "ARS", 5, "Reserva líquida para oportunidades", isCaucion = true)
        )
    )

    fun forCode(code: String): HorizonPolicy = when (code.trim().uppercase()) {
        "CORTO_PLAZO" -> CORTO
        "MEDIANO_PLAZO" -> MEDIANO
        else -> LARGO
    }

    fun all(): List<HorizonPolicy> = listOf(CORTO, MEDIANO, LARGO)
}
