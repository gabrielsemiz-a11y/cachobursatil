package com.cachobursatil.android.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "portafolios")
data class PortfolioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val objetivo: String = "LARGO_PLAZO",
    val nota: String = "",
    @ColumnInfo(name = "creado_en") val creadoEn: String,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: String
)

@Serializable
@Entity(
    tableName = "cartera_saldos",
    primaryKeys = ["portfolio_id", "moneda"]
)
data class PortfolioBalanceEntity(
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val moneda: String,
    val disponible: Double,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: String
)

@Serializable
@Entity(
    tableName = "posiciones",
    primaryKeys = ["portfolio_id", "ticker"]
)
data class PositionEntity(
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val ticker: String,
    @ColumnInfo(name = "tipo_activo") val tipoActivo: String,
    val moneda: String = "ARS",
    val cantidad: Double = 0.0,
    @ColumnInfo(name = "precio_promedio") val precioPromedio: Double = 0.0,
    @ColumnInfo(name = "ultimo_precio") val ultimoPrecio: Double = 0.0,
    val tir: Double? = null,
    val paridad: Double? = null,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: String
)

@Serializable
@Entity(
    tableName = "cauciones",
    indices = [Index(value = ["portfolio_id", "estado"])]
)
data class CaucionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val moneda: String = "ARS",
    val capital: Double,
    val tna: Double,
    @ColumnInfo(name = "plazo_dias") val plazoDias: Int,
    @ColumnInfo(name = "fecha_inicio") val fechaInicio: String,
    @ColumnInfo(name = "fecha_vencimiento") val fechaVencimiento: String,
    @ColumnInfo(name = "monto_final") val montoFinal: Double,
    val estado: String = "ACTIVA"
)

@Serializable
@Entity(
    tableName = "operaciones",
    indices = [Index(value = ["portfolio_id", "fecha"])]
)
data class OperationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val fecha: String,
    val ticker: String,
    @ColumnInfo(name = "tipo_activo") val tipoActivo: String,
    val lado: String,
    val cantidad: Double,
    @ColumnInfo(name = "precio_unitario") val precioUnitario: Double,
    val arancel: Double = 0.0,
    @ColumnInfo(name = "total_neto") val totalNeto: Double,
    val moneda: String = "ARS"
)

@Serializable
@Entity(tableName = "alertas_precio")
data class PriceAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "creado_en") val creadoEn: String,
    val ticker: String,
    @ColumnInfo(name = "tipo_activo") val tipoActivo: String = "CEDEAR",
    val moneda: String = "ARS",
    @ColumnInfo(name = "precio_objetivo") val precioObjetivo: Double,
    val nota: String = ""
)

@Serializable
@Entity(tableName = "catalogo_custom")
data class CustomAssetEntity(
    @PrimaryKey val ticker: String,
    val nombre: String,
    @ColumnInfo(name = "tipo_activo") val tipoActivo: String = "CEDEAR",
    val moneda: String = "ARS",
    @ColumnInfo(name = "yf_quote") val yfQuote: String = "",
    @ColumnInfo(name = "yf_us") val yfUs: String = "",
    @ColumnInfo(name = "perfil_base") val perfilBase: String = "MEDIANO",
    val megatendencia: String = "",
    @ColumnInfo(name = "creado_en") val creadoEn: String
)

@Serializable
@Entity(
    tableName = "revisiones_cartera",
    indices = [Index(value = ["portfolio_id"])]
)
data class PortfolioReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    @ColumnInfo(name = "creado_en") val creadoEn: String,
    @ColumnInfo(name = "patrimonio_ars") val patrimonioArs: Double,
    val resumen: String,
    @ColumnInfo(name = "decisiones_json") val decisionesJson: String,
    val ejecutada: Int = 0
)

@Serializable
@Entity(
    tableName = "noticias_rag",
    indices = [Index(value = ["url_hash"], unique = true)]
)
data class NewsRagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "url_hash") val urlHash: String,
    val fuente: String,
    val titulo: String,
    val url: String,
    @ColumnInfo(name = "publicada_en") val publicadaEn: String,
    @ColumnInfo(name = "hecho_clave") val hechoClave: String,
    @ColumnInfo(name = "activos_json") val activosJson: String = "[]",
    val sesgo: String = "neutral",
    val relevancia: Int = 3,
    val categoria: String = "mercado",
    @ColumnInfo(name = "creado_en") val creadoEn: String
)
