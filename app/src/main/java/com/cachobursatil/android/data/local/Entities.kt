package com.cachobursatil.android.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "portafolios")
data class PortfolioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val objetivo: String = "LARGO_PLAZO", // CORTO_PLAZO, MEDIANO_PLAZO, LARGO_PLAZO
    @ColumnInfo(name = "creado_en") val creadoEn: String
)

@Serializable
@Entity(
    tableName = "cartera_saldos",
    primaryKeys = ["portfolio_id", "moneda"],
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolio_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class BalanceEntity(
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val moneda: String, // ARS o USD
    val disponible: Double,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: String
)

@Serializable
@Entity(
    tableName = "posiciones",
    primaryKeys = ["portfolio_id", "ticker", "moneda"],
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolio_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PositionEntity(
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val ticker: String,
    val moneda: String, // ARS o USD
    val tipo: String,   // CEDEAR, ACCION, BONO, LETRA, ON
    val cantidad: Double,
    @ColumnInfo(name = "precio_promedio") val precioPromedio: Double,
    @ColumnInfo(name = "ultimo_precio") val ultimoPrecio: Double,
    @ColumnInfo(name = "escala_vn") val escalaVn: Int = 1, // 1 o 100
    val tir: Double = 0.0,
    val paridad: Double = 0.0,
    @ColumnInfo(name = "fecha_vencimiento") val fechaVencimiento: String = "",
    @ColumnInfo(name = "tipo_ajuste") val tipoAjuste: String = "", // TASA_FIJA, CER, USD_SOBERANO, ON_USD
    @ColumnInfo(name = "esquema_pago") val esquemaPago: String = "", // BULLET, AMORTIZABLE
    val legislacion: String = "", // LEY_NY, LEY_ARG
    @ColumnInfo(name = "cupon_anual") val cuponAnual: Double = 0.0,
    @ColumnInfo(name = "actualizado_en") val actualizadoEn: String
)

@Serializable
@Entity(
    tableName = "cauciones",
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolio_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("portfolio_id")]
)
data class CaucionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val moneda: String = "ARS",
    val capital: Double,
    val tna: Double,
    @ColumnInfo(name = "plazo_dias") val plazoDias: Int,
    @ColumnInfo(name = "interes_estimado") val interesEstimado: Double,
    @ColumnInfo(name = "arancel_estimado") val arancelEstimado: Double = 0.0,
    @ColumnInfo(name = "monto_final") val montoFinal: Double,
    @ColumnInfo(name = "fecha_inicio") val fechaInicio: String,
    @ColumnInfo(name = "fecha_vencimiento") val fechaVencimiento: String,
    val estado: String = "ACTIVA" // ACTIVA o LIQUIDADA
)

@Serializable
@Entity(
    tableName = "operaciones",
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolio_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("portfolio_id")]
)
data class OperationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val fecha: String,
    val ticker: String,
    val tipo: String,
    val lado: String, // COMPRA, VENTA, AJUSTE_SALDO, CAUCION_ALTA, CAUCION_LIQ
    val moneda: String,
    val cantidad: Double,
    @ColumnInfo(name = "precio_unitario") val precioUnitario: Double,
    val arancel: Double,
    @ColumnInfo(name = "total_neto") val totalNeto: Double,
    val nota: String = ""
)

@Serializable
@Entity(tableName = "alertas_precio")
data class PriceAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticker: String,
    val tipo: String,
    val moneda: String = "ARS",
    val condicion: String = "MENOR_IGUAL", // MENOR_IGUAL (<=) o MAYOR_IGUAL (>=)
    @ColumnInfo(name = "precio_objetivo") val precioObjetivo: Double,
    val nota: String = "",
    val activa: Boolean = true,
    @ColumnInfo(name = "creada_en") val creadaEn: String
)

@Serializable
@Entity(tableName = "activos_personalizados")
data class CustomAssetEntity(
    @PrimaryKey val ticker: String,
    val nombre: String,
    val tipo: String,
    val moneda: String,
    @ColumnInfo(name = "agregado_en") val agregadoEn: String
)

@Serializable
@Entity(tableName = "noticias_mercado")
data class NewsItemEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val fuente: String,
    val url: String,
    @ColumnInfo(name = "publicada_en") val publicadaEn: String,
    val resumen: String = "",
    val sesgo: String = "Neutral", // Positiva, Negativa, Neutral
    @ColumnInfo(name = "activos_csv") val activosCsv: String = "",
    @ColumnInfo(name = "guardada_en") val guardadaEn: String
)

@Serializable
@Entity(
    tableName = "revisiones_cartera",
    foreignKeys = [
        ForeignKey(
            entity = PortfolioEntity::class,
            parentColumns = ["id"],
            childColumns = ["portfolio_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("portfolio_id")]
)
data class PortfolioReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "portfolio_id") val portfolioId: Long,
    val fecha: String,
    @ColumnInfo(name = "puntaje_salud") val puntajeSalud: Int,
    @ColumnInfo(name = "resumen_texto") val resumenTexto: String,
    @ColumnInfo(name = "decisiones_json") val decisionesJson: String,
    val ejecutada: Boolean = false
)
