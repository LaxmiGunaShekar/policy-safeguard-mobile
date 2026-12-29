package com.policysafeguard.mobile.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.policysafeguard.mobile.engine.RiskEngine
import com.policysafeguard.mobile.model.AiSummaryResult
import com.policysafeguard.mobile.model.RiskLevel
import com.policysafeguard.mobile.model.RiskReport
import com.policysafeguard.mobile.model.Severity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a crisp high-DPI PNG Visual Report Card via Android Canvas
 * and opens the native Share Sheet (WhatsApp, Gmail, Save to Gallery, etc.).
 * Height is calculated dynamically from wrapped line counts so nothing ever clips.
 */
object ReportCardRenderer {

    private const val WIDTH = 1080
    private const val PAD = 44f
    private const val INNER_W = WIDTH - PAD * 2f

    fun shareReportCard(context: Context, report: RiskReport, aiSummary: AiSummaryResult?): Result<File> =
        runCatching {
            val bitmap = renderBitmap(report, aiSummary)
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeName = report.sourceLabel.replace(Regex("[^a-zA-Z0-9]+"), "-").trim('-').lowercase()
                .ifBlank { "policy" }.take(32)
            val file = File(dir, "policy-safeguard-$safeName.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Policy Safeguard report for ${report.sourceLabel}: ${report.overallRiskScore}/100 (${report.riskLevel.label})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Report Card"))
            file
        }

    fun renderBitmap(report: RiskReport, aiSummary: AiSummaryResult?): Bitmap {
        val groups = RiskEngine.groupMatches(report.matches).take(6)
        val checks = report.complianceChecks
        val passedCount = checks.count { it.present }
        val compPct = if (checks.isNotEmpty()) (passedCount * 100) / checks.size else 0

        val measurePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val aiLines = if (aiSummary != null && aiSummary.summary.isNotBlank()) {
            wrapText(aiSummary.summary, measurePaint, INNER_W - 60f, 5)
        } else emptyList()

        val clauseDescPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val clauseHeights = groups.map { g ->
            val lines = wrapText(g.descriptions.firstOrNull().orEmpty(), clauseDescPaint, INNER_W - 92f, 2)
            lines to (62f + lines.size * 30f + if (g.contextNote.isNotEmpty()) 34f else 0f)
        }

        val headerH = 176f
        val heroH = 310f
        val aiH = if (aiLines.isNotEmpty()) 76f + aiLines.size * 34f + 26f else 0f
        val clausesCardH = 88f + if (clauseHeights.isEmpty()) 90f else clauseHeights.sumOf { (it.second + 14f).toDouble() }.toFloat()
        val compCardH = 104f + checks.size * 68f + 18f
        val footerH = 86f
        val totalH = (headerH + 30f + heroH + (if (aiH > 0) 24f + aiH else 0f) + 24f + clausesCardH + 24f + compCardH + 30f + footerH).toInt()

        val bmp = Bitmap.createBitmap(WIDTH, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val tPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

        // Background
        canvas.drawColor(Color.parseColor("#F1F5F9"))

        // Header banner
        paint.shader = LinearGradient(0f, 0f, WIDTH.toFloat(), headerH, Color.parseColor("#0F172A"), Color.parseColor("#1E1B4B"), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), headerH, paint)
        paint.shader = null

        paint.shader = LinearGradient(0f, 0f, WIDTH.toFloat(), 0f, Color.parseColor("#6366F1"), Color.parseColor("#34D399"), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, headerH - 6f, WIDTH.toFloat(), headerH, paint)
        paint.shader = null

        // Logo badge
        val logoRect = RectF(PAD, 44f, PAD + 84f, 128f)
        paint.color = Color.parseColor("#4F46E5")
        canvas.drawRoundRect(logoRect, 20f, 20f, paint)
        tPaint.color = Color.WHITE
        tPaint.textSize = 42f
        tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        tPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("PS", logoRect.centerX(), logoRect.centerY() + 15f, tPaint)
        tPaint.textAlign = Paint.Align.LEFT

        tPaint.textSize = 42f
        canvas.drawText("Policy Safeguard", PAD + 108f, 82f, tPaint)
        tPaint.color = Color.parseColor("#A5B4FC")
        tPaint.textSize = 23f
        tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("Android Context-Aware Report Card", PAD + 108f, 118f, tPaint)

        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        tPaint.textAlign = Paint.Align.RIGHT
        tPaint.color = Color.parseColor("#CBD5E1")
        tPaint.textSize = 21f
        canvas.drawText(dateStr, WIDTH - PAD, 84f, tPaint)
        canvas.drawText("v1.0", WIDTH - PAD, 116f, tPaint)
        tPaint.textAlign = Paint.Align.LEFT

        val levelColor = when (report.riskLevel) {
            RiskLevel.SAFE -> Color.parseColor("#10B981")
            RiskLevel.CAUTION -> Color.parseColor("#F59E0B")
            RiskLevel.DANGEROUS -> Color.parseColor("#EF4444")
        }
        val levelBg = when (report.riskLevel) {
            RiskLevel.SAFE -> Color.parseColor("#DCFCE7")
            RiskLevel.CAUTION -> Color.parseColor("#FEF3C7")
            RiskLevel.DANGEROUS -> Color.parseColor("#FEE2E2")
        }
        val levelText = when (report.riskLevel) {
            RiskLevel.SAFE -> Color.parseColor("#166534")
            RiskLevel.CAUTION -> Color.parseColor("#92400E")
            RiskLevel.DANGEROUS -> Color.parseColor("#991B1B")
        }

        // Hero card
        var y = headerH + 30f
        val heroRect = RectF(PAD, y, WIDTH - PAD, y + heroH)
        paint.color = Color.WHITE
        canvas.drawRoundRect(heroRect, 24f, 24f, paint)
        paint.color = levelColor
        canvas.drawRoundRect(RectF(PAD, y, WIDTH - PAD, y + 10f), 8f, 8f, paint)

        // Score ring
        val cx = PAD + 130f
        val cy = y + 150f
        val r = 82f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 18f
        paint.color = Color.parseColor("#E2E8F0")
        canvas.drawCircle(cx, cy, r, paint)
        paint.color = levelColor
        paint.strokeCap = Paint.Cap.ROUND
        canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, (report.overallRiskScore * 3.6f), false, paint)
        paint.style = Paint.Style.FILL

        tPaint.textAlign = Paint.Align.CENTER
        tPaint.color = Color.parseColor("#0F172A")
        tPaint.textSize = 58f
        tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("${report.overallRiskScore}", cx, cy + 16f, tPaint)
        tPaint.color = Color.parseColor("#64748B")
        tPaint.textSize = 20f
        canvas.drawText("/ 100", cx, cy + 46f, tPaint)
        tPaint.textAlign = Paint.Align.LEFT

        val ix = PAD + 258f
        paint.color = levelBg
        canvas.drawRoundRect(RectF(ix, y + 48f, ix + 190f, y + 88f), 20f, 20f, paint)
        tPaint.color = levelText
        tPaint.textSize = 20f
        tPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(report.riskLevel.label.uppercase(), ix + 95f, y + 75f, tPaint)
        tPaint.textAlign = Paint.Align.LEFT

        tPaint.color = Color.parseColor("#0F172A")
        tPaint.textSize = 38f
        canvas.drawText(truncate(report.sourceLabel, tPaint, INNER_W - 290f), ix, y + 140f, tPaint)

        tPaint.color = Color.parseColor("#4F46E5")
        tPaint.textSize = 22f
        tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("Context: ${report.contextLabel}", ix, y + 178f, tPaint)

        // 3 stat tiles
        val tiles = listOf(
            Triple("${report.severityCounts.red}", "CRITICAL", "#FEF2F2" to "#991B1B"),
            Triple("${report.severityCounts.yellow}", "WARNING", "#FFFBEB" to "#92400E"),
            Triple("${report.severityCounts.green}", "INFO", "#F0FDF4" to "#166534")
        )
        val tileW = 212f
        val tileGap = 16f
        tiles.forEachIndexed { idx, (num, lbl, colors) ->
            val tx = ix + idx * (tileW + tileGap)
            val ty = y + 206f
            paint.color = Color.parseColor(colors.first)
            canvas.drawRoundRect(RectF(tx, ty, tx + tileW, ty + 78f), 14f, 14f, paint)
            tPaint.textAlign = Paint.Align.CENTER
            tPaint.color = Color.parseColor(colors.second)
            tPaint.textSize = 32f
            tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(num, tx + tileW / 2f, ty + 40f, tPaint)
            tPaint.textSize = 15f
            canvas.drawText(lbl, tx + tileW / 2f, ty + 64f, tPaint)
        }
        tPaint.textAlign = Paint.Align.LEFT

        y += heroH + 24f

        // Optional AI Summary card
        if (aiLines.isNotEmpty() && aiSummary != null) {
            paint.shader = LinearGradient(PAD, y, WIDTH - PAD, y + aiH, Color.parseColor("#EEF2FF"), Color.parseColor("#F5F3FF"), Shader.TileMode.CLAMP)
            canvas.drawRoundRect(RectF(PAD, y, WIDTH - PAD, y + aiH), 20f, 20f, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = Color.parseColor("#C7D2FE")
            canvas.drawRoundRect(RectF(PAD, y, WIDTH - PAD, y + aiH), 20f, 20f, paint)
            paint.style = Paint.Style.FILL

            val badgeTxt = when (aiSummary.source) {
                "gemini" -> "AI LAWYER TL;DR · GEMINI"
                "backend" -> "AI LAWYER TL;DR · BACKEND"
                else -> "SUMMARY · ON-DEVICE MODE"
            }
            tPaint.color = Color.parseColor("#3730A3")
            tPaint.textSize = 19f
            tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(badgeTxt, PAD + 28f, y + 42f, tPaint)

            tPaint.color = Color.parseColor("#1E293B")
            tPaint.textSize = 24f
            tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            aiLines.forEachIndexed { idx, ln ->
                canvas.drawText(ln, PAD + 28f, y + 82f + idx * 34f, tPaint)
            }
            y += aiH + 24f
        }

        // Top Flagged Clauses card
        canvas.drawRoundRect(RectF(PAD, y, WIDTH - PAD, y + clausesCardH), 20f, 20f, paint.apply { color = Color.WHITE })
        tPaint.color = Color.parseColor("#0F172A")
        tPaint.textSize = 28f
        tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("Top Flagged Clauses", PAD + 28f, y + 50f, tPaint)

        var cyItem = y + 76f
        if (groups.isEmpty()) {
            paint.color = Color.parseColor("#F0FDF4")
            canvas.drawRoundRect(RectF(PAD + 24f, cyItem, WIDTH - PAD - 24f, cyItem + 68f), 14f, 14f, paint)
            tPaint.color = Color.parseColor("#166534")
            tPaint.textSize = 23f
            canvas.drawText("No risky clauses detected.", PAD + 48f, cyItem + 42f, tPaint)
        } else {
            groups.forEachIndexed { i, g ->
                val (dLines, h) = clauseHeights[i]
                val sColor = when (g.severity) {
                    Severity.RED -> "#EF4444"
                    Severity.YELLOW -> "#F59E0B"
                    Severity.GREEN -> "#10B981"
                }
                paint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(RectF(PAD + 24f, cyItem, WIDTH - PAD - 24f, cyItem + h), 14f, 14f, paint)
                paint.color = Color.parseColor(sColor)
                canvas.drawRoundRect(RectF(PAD + 24f, cyItem, PAD + 32f, cyItem + h), 6f, 6f, paint)

                tPaint.color = Color.parseColor("#0F172A")
                tPaint.textSize = 23f
                tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                canvas.drawText(truncate(g.category, tPaint, INNER_W - 220f), PAD + 50f, cyItem + 34f, tPaint)

                tPaint.textAlign = Paint.Align.RIGHT
                tPaint.color = Color.parseColor(sColor)
                tPaint.textSize = 17f
                canvas.drawText(g.severity.label.uppercase(), WIDTH - PAD - 44f, cyItem + 32f, tPaint)
                tPaint.textAlign = Paint.Align.LEFT

                tPaint.color = Color.parseColor("#475569")
                tPaint.textSize = 22f
                tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                dLines.forEachIndexed { li, ln ->
                    canvas.drawText(ln, PAD + 50f, cyItem + 66f + li * 30f, tPaint)
                }
                if (g.contextNote.isNotEmpty()) {
                    tPaint.color = Color.parseColor("#3730A3")
                    tPaint.textSize = 18f
                    tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    canvas.drawText(truncate("Context: ${g.contextNote}", tPaint, INNER_W - 100f), PAD + 50f, cyItem + 66f + dLines.size * 30f + 4f, tPaint)
                }
                cyItem += h + 14f
            }
        }
        y += clausesCardH + 24f

        // Compliance Checklist card
        paint.color = Color.WHITE
        canvas.drawRoundRect(RectF(PAD, y, WIDTH - PAD, y + compCardH), 20f, 20f, paint)
        tPaint.color = Color.parseColor("#0F172A")
        tPaint.textSize = 28f
        tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("Compliance Checklist", PAD + 28f, y + 50f, tPaint)

        tPaint.textAlign = Paint.Align.RIGHT
        tPaint.color = if (compPct >= 65) Color.parseColor("#059669") else Color.parseColor("#D97706")
        canvas.drawText("$compPct%", WIDTH - PAD - 28f, y + 50f, tPaint)
        tPaint.textAlign = Paint.Align.LEFT

        paint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(RectF(PAD + 28f, y + 66f, WIDTH - PAD - 28f, y + 80f), 7f, 7f, paint)
        if (compPct > 0) {
            paint.color = if (compPct >= 65) Color.parseColor("#10B981") else Color.parseColor("#F59E0B")
            val barW = ((INNER_W - 56f) * compPct) / 100f
            canvas.drawRoundRect(RectF(PAD + 28f, y + 66f, PAD + 28f + barW, y + 80f), 7f, 7f, paint)
        }

        var ry = y + 98f
        for (c in checks) {
            paint.color = Color.parseColor(if (c.present) "#F0FDF4" else "#FFFBEB")
            canvas.drawRoundRect(RectF(PAD + 24f, ry, WIDTH - PAD - 24f, ry + 56f), 12f, 12f, paint)

            paint.color = Color.parseColor(if (c.present) "#10B981" else "#F59E0B")
            canvas.drawCircle(PAD + 54f, ry + 28f, 14f, paint)
            tPaint.textAlign = Paint.Align.CENTER
            tPaint.color = Color.WHITE
            tPaint.textSize = 18f
            tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(if (c.present) "✓" else "!", PAD + 54f, ry + 34f, tPaint)
            tPaint.textAlign = Paint.Align.LEFT

            tPaint.color = Color.parseColor("#0F172A")
            tPaint.textSize = 21f
            canvas.drawText(truncate(c.title, tPaint, INNER_W - 310f), PAD + 84f, ry + 35f, tPaint)

            tPaint.textAlign = Paint.Align.RIGHT
            tPaint.color = Color.parseColor("#64748B")
            tPaint.textSize = 17f
            tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            canvas.drawText(c.regulation, WIDTH - PAD - 42f, ry + 34f, tPaint)
            tPaint.textAlign = Paint.Align.LEFT
            ry += 68f
        }

        // Footer
        val footY = totalH - footerH
        paint.color = Color.WHITE
        canvas.drawRect(0f, footY, WIDTH.toFloat(), totalH.toFloat(), paint)
        paint.color = Color.parseColor("#E2E8F0")
        canvas.drawRect(0f, footY, WIDTH.toFloat(), footY + 2f, paint)
        tPaint.color = Color.parseColor("#334155")
        tPaint.textSize = 20f
        tPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("Generated on-device by Policy Safeguard Android", PAD, footY + 50f, tPaint)

        return bmp
    }

    private fun wrapText(text: String, paint: TextPaint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.replace(Regex("""\s+"""), " ").trim().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = words[0]
        for (i in 1 until words.size) {
            val cand = "$current ${words[i]}"
            if (paint.measureText(cand) <= maxWidth) {
                current = cand
            } else if (lines.size < maxLines - 1) {
                lines.add(current)
                current = words[i]
            } else {
                var tail = current
                while (tail.isNotEmpty() && paint.measureText("$tail…") > maxWidth) {
                    tail = tail.dropLast(1).trimEnd()
                }
                lines.add("$tail…")
                return lines
            }
        }
        lines.add(current)
        return lines
    }

    private fun truncate(text: String, paint: TextPaint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var s = text
        while (s.isNotEmpty() && paint.measureText("$s…") > maxWidth) s = s.dropLast(1)
        return "$s…"
    }
}
