package com.cachobursatil.android.domain.engine

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {

    fun generateAnalysisPdf(context: Context, result: FullAnalysisResult): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 52f

        val titlePaint = Paint().apply { textSize = 18f; typeface = Typeface.DEFAULT_BOLD }
        val sectionPaint = Paint().apply { textSize = 13f; typeface = Typeface.DEFAULT_BOLD }
        val bodyPaint = Paint().apply { textSize = 10.5f; typeface = Typeface.DEFAULT }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        fun drawWrapped(text: String, paint: Paint, lineStep: Float = 15f) {
            val words = text.split(" ")
            var line = ""
            val maxW = pageWidth - margin * 2
            for (w in words) {
                val test = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(test) > maxW && line.isNotEmpty()) {
                    ensureSpace(lineStep)
                    canvas.drawText(line, margin, y, paint)
                    y += lineStep
                    line = w
                } else {
                    line = test
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(lineStep)
                canvas.drawText(line, margin, y, paint)
                y += lineStep
            }
        }

        canvas.drawText("Cacho Bursátil · Informe de ${result.ticker}", margin, y, titlePaint)
        y += 24f
        drawWrapped(
            "Precio: ${Formatters.money(result.technical.lastClose, result.currency)} · Señal técnica: ${result.technical.tradingViewSummary} · RSI(14): ${"%.1f".format(result.technical.rsi14)}",
            bodyPaint
        )
        y += 10f

        ensureSpace(20f)
        canvas.drawText("Veredicto (${result.verdict.accion} · Confianza ${result.verdict.confianza}%)", margin, y, sectionPaint)
        y += 18f
        drawWrapped(result.verdict.resumen, bodyPaint)
        result.verdict.puntosClave.forEach { drawWrapped("• $it", bodyPaint) }
        drawWrapped("Entrada sugerida: ${result.verdict.entradaSugerida}", bodyPaint)
        drawWrapped("Control de riesgo: ${result.verdict.riesgo}", bodyPaint)
        y += 10f

        result.fixedIncome?.let { fi ->
            ensureSpace(20f)
            canvas.drawText("Evaluación de Renta Fija (${fi.tipoAjusteLabel})", margin, y, sectionPaint)
            y += 18f
            drawWrapped("${fi.veredictoCorto} · ${fi.tirLabel} · Vencimiento: ${fi.vencimientoLabel}", bodyPaint)
            drawWrapped(fi.explicacion, bodyPaint)
            y += 10f
        }

        ensureSpace(20f)
        canvas.drawText(
            "Comité de 13 Inversores (${result.committee.comprarCount} a favor · ${result.committee.mantenerCount} esperan · ${result.committee.venderCount} en contra)",
            margin,
            y,
            sectionPaint
        )
        y += 18f
        result.committee.votes.forEach { v ->
            drawWrapped("${v.nombre} (${v.voto}): ${v.motivo}", bodyPaint)
        }

        doc.finishPage(page)
        val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(outDir, "informe_${result.ticker}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
