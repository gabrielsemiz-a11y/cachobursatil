package com.cachobursatil.android.domain.engine

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.cachobursatil.android.data.remote.AssetAnalysisVerdict
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object PdfReportGenerator {

    fun generateAnalysisPdf(
        context: Context,
        technical: TechnicalSnapshot,
        verdict: AssetAnalysisVerdict?,
        committee: CommitteeReport?
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(16, 120, 85)
            textSize = 18f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10.5f
        }

        var y = 46f
        val x = 36f
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

        canvas.drawText("Cacho Bursátil — Informe de Inversión: ${technical.ticker}", x, y, titlePaint)
        y += 20f
        canvas.drawText("Generado: $stamp · Moneda: ${technical.currencyResolved} · Fuente: Yahoo Finance / Data912", x, y, bodyPaint)
        y += 26f

        canvas.drawText("1. Métricas Técnicas y Fundamentales", x, y, headerPaint)
        y += 18f
        canvas.drawText("Último precio: ${String.format("%.2f", technical.lastClose)} | Var 30d: ${String.format("%.1f", technical.monthlyReturnPct)}% | Volatilidad anual: ${String.format("%.1f", technical.annualizedVolatilityPct)}%", x, y, bodyPaint)
        y += 15f
        canvas.drawText("RSI(14): ${String.format("%.1f", technical.rsi14)} | Señal TradingView: ${technical.gaugeLabel} | Bollinger: ${technical.bollingerStatus}", x, y, bodyPaint)
        y += 15f
        canvas.drawText("Soporte 20d: ${String.format("%.2f", technical.soporte20d)} | Resistencia 20d: ${String.format("%.2f", technical.resistencia20d)} | Rango 52s: ${String.format("%.2f", technical.low52w)} - ${String.format("%.2f", technical.high52w)}", x, y, bodyPaint)
        y += 15f
        canvas.drawText("Buffett: ${technical.buffettLabel} | Temática Fink: ${technical.megatendencia}", x, y, bodyPaint)
        y += 26f

        if (verdict != null) {
            canvas.drawText("2. Veredicto Rápido: ${verdict.accion} (Confianza ${verdict.confianzaPct}% · Riesgo ${verdict.riesgo})", x, y, headerPaint)
            y += 18f
            wrapLine(verdict.resumenEjecutivo, 86).forEach { line ->
                canvas.drawText(line, x, y, bodyPaint)
                y += 14f
            }
            verdict.puntosClave.forEach { pt ->
                canvas.drawText("• ${pt.take(84)}", x + 6f, y, bodyPaint)
                y += 14f
            }
            y += 12f
        }

        if (committee != null) {
            val c = committee.consensus
            canvas.drawText("3. Comité de Leyendas (${committee.filter.label}) — Consenso: ${c.veredicto}", x, y, headerPaint)
            y += 18f
            canvas.drawText(
                "Tablero: ${c.aFavor} a favor · ${c.aLaEspera} a la espera · ${c.enContra} en contra | Score: ${String.format("%.2f", c.scorePonderado)} | Tope Risk Manager: ${String.format("%.1f", committee.maxPositionPct)}%",
                x, y, bodyPaint
            )
            y += 18f
            committee.votes.forEach { v ->
                if (y > 800f) return@forEach
                val tag = when {
                    v.senal > 0 -> "[A FAVOR]"
                    v.senal < 0 -> "[EN CONTRA]"
                    else -> "[ESPERA]"
                }
                val line = "${v.nombre} $tag (${(v.confianza * 100).toInt()}%): ${v.motivo}".take(90)
                canvas.drawText(line, x, y, bodyPaint)
                y += 14f
            }
        }

        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "informe_${technical.ticker}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    private fun wrapLine(text: String, maxChars: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            if (current.length + w.length + 1 > maxChars) {
                lines.add(current.toString())
                current = StringBuilder(w)
            } else {
                if (current.isNotEmpty()) current.append(" ")
                current.append(w)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
