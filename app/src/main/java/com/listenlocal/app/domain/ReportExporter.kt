package com.listenlocal.app.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import kotlin.math.max

object ReportExporter {
    private const val WIDTH = 1080
    private const val PADDING = 72f
    private val MINT = Color.rgb(123, 224, 173)
    private val AMBER = Color.rgb(255, 196, 120)
    private val CORAL = Color.rgb(255, 146, 166)
    private val WHITE = Color.rgb(246, 247, 255)
    private val BG_TOP = Color.rgb(13, 17, 23)
    private val BG_MID = Color.rgb(27, 18, 51)
    private val BG_BOTTOM = Color.rgb(16, 43, 42)

    suspend fun export(context: Context, uri: Uri, stats: YearStats) = withContext(Dispatchers.IO) {
        val bitmap = render(stats)
        try {
            val output = context.contentResolver.openOutputStream(uri)
                ?: throw IOException("无法打开导出文件")
            output.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IOException("图片编码失败")
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun render(stats: YearStats): Bitmap {
        val topSongCount = stats.topSongs.size.coerceAtMost(5)
        val topArtistCount = stats.topArtists.size.coerceAtMost(3)
        val songsTop = 1590f
        val songsHeight = if (topSongCount == 0) 350f else 150f + topSongCount * 142f + 24f
        val songsBottom = songsTop + songsHeight
        val artistsHeight = if (topArtistCount == 0) 0f else 150f + topArtistCount * 94f + 24f
        val artistsTop = songsBottom + if (artistsHeight > 0f) 40f else 0f
        val contentBottom = if (artistsHeight > 0f) artistsTop + artistsHeight else songsBottom
        val height = (contentBottom + 230f).toInt()
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val left = PADDING
        val right = WIDTH - PADDING

        // Background gradient and soft ambient lights.
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), height.toFloat(),
                intArrayOf(BG_TOP, BG_MID, BG_BOTTOM), null, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), height.toFloat(), background)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(
            WIDTH * 0.88f, 80f, 500f,
            intArrayOf(withAlpha(MINT, 100), withAlpha(MINT, 0)), null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(WIDTH * 0.88f, 80f, 500f, glow)
        glow.shader = RadialGradient(
            40f, height * 0.55f, 460f,
            intArrayOf(withAlpha(CORAL, 72), withAlpha(CORAL, 0)), null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(40f, height * 0.55f, 460f, glow)
        glow.shader = RadialGradient(
            WIDTH * 0.72f, height * 0.95f, 520f,
            intArrayOf(withAlpha(AMBER, 58), withAlpha(AMBER, 0)), null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(WIDTH * 0.72f, height * 0.95f, 520f, glow)

        // Header.
        val brand = paint(30f, MINT, bold = true).apply { letterSpacing = 0.08f }
        canvas.drawText("听迹  /  LISTENING TRACES", left, 112f, brand)
        val yearPaint = paint(156f, WHITE, bold = true)
        val yearText = stats.year.toString()
        canvas.drawText(yearText, left, 296f, yearPaint)
        val yearWidth = yearPaint.measureText(yearText)
        canvas.drawText("年度聆听报告", left + yearWidth + 28f, 286f, paint(58f, withAlpha(WHITE, 228), bold = true))
        canvas.drawText("把耳朵走过的路，留成一张长图。", left, 372f, paint(38f, withAlpha(WHITE, 188)))

        // Summary card.
        drawCard(canvas, left, 440f, right, 900f)
        canvas.drawText("年度累计聆听", left + 52f, 522f, paint(34f, withAlpha(WHITE, 188)))
        canvas.drawText(formatRoundedDuration(stats.totalMs), left + 52f, 634f, paint(86f, MINT, bold = true))
        val metrics = listOf(
            "有效播放" to "${stats.playCount} 次",
            "邂逅曲目" to "${stats.uniqueSongs} 首",
            "活跃天数" to "${stats.activeDays} 天",
        )
        val metricWidth = (right - left - 104f) / 3f
        metrics.forEachIndexed { index, (label, value) ->
            val x = left + 52f + index * metricWidth
            canvas.drawText(value, x, 766f, paint(46f, WHITE, bold = true))
            canvas.drawText(label, x, 818f, paint(30f, withAlpha(WHITE, 172)))
            if (index < 2) {
                val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = withAlpha(WHITE, 30)
                    strokeWidth = 2f
                }
                canvas.drawLine(x + metricWidth - 30f, 722f, x + metricWidth - 30f, 812f, divider)
            }
        }

        // Monthly rhythm card.
        drawCard(canvas, left, 940f, right, 1540f)
        canvas.drawText("月度聆听节奏", left + 48f, 1020f, paint(42f, WHITE, bold = true))
        canvas.drawText("单位：分钟", left + 48f, 1066f, paint(28f, withAlpha(WHITE, 150)))
        val chartLeft = left + 48f
        val chartRight = right - 48f
        val slot = (chartRight - chartLeft) / 12f
        val baseline = 1404f
        val maxBarHeight = 250f
        val maxMonth = stats.monthlyMs.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        for (index in 0 until 12) {
            val value = stats.monthlyMs.getOrElse(index) { 0L }
            val fraction = (value.toFloat() / maxMonth.toFloat()).coerceIn(0f, 1f)
            val centerX = chartLeft + slot * index + slot / 2f
            val barWidth = 46f
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(WHITE, 22) }
            canvas.drawRoundRect(
                RectF(centerX - barWidth / 2f, baseline - maxBarHeight, centerX + barWidth / 2f, baseline),
                23f, 23f, track,
            )
            if (value > 0L) {
                val barHeight = max(10f, maxBarHeight * fraction)
                val barTop = baseline - barHeight
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, barTop, 0f, baseline,
                        if (index % 2 == 0) MINT else AMBER,
                        if (index % 2 == 0) Color.rgb(80, 190, 190) else CORAL,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(
                    RectF(centerX - barWidth / 2f, barTop, centerX + barWidth / 2f, baseline),
                    23f, 23f, bar,
                )
                canvas.drawText(
                    minutesLabel(value),
                    centerX,
                    barTop - 14f,
                    paint(23f, withAlpha(WHITE, 195), align = Paint.Align.CENTER),
                )
            }
            canvas.drawText(
                (index + 1).toString(),
                centerX,
                1470f,
                paint(27f, withAlpha(WHITE, 165), align = Paint.Align.CENTER),
            )
        }

        // Top songs card.
        drawCard(canvas, left, songsTop, right, songsBottom)
        canvas.drawText("年度单曲", left + 48f, songsTop + 74f, paint(42f, WHITE, bold = true))
        if (stats.topSongs.isEmpty()) {
            canvas.drawText(
                "这一年还没有留下聆听足迹",
                left + 48f,
                songsTop + 220f,
                paint(32f, withAlpha(WHITE, 165)),
            )
        } else {
            stats.topSongs.take(5).forEachIndexed { index, song ->
                val rowTop = songsTop + 112f + index * 142f
                canvas.drawText(
                    "%02d".format(index + 1),
                    left + 48f,
                    rowTop + 64f,
                    paint(34f, MINT, bold = true),
                )
                drawArtTile(canvas, left + 116f, rowTop + 12f, index)
                val textLeft = left + 230f
                val titlePaint = paint(38f, WHITE, bold = true)
                canvas.drawText(
                    ellipsize(song.title, titlePaint, right - 210f - textLeft),
                    textLeft, rowTop + 52f, titlePaint,
                )
                val artistPaint = paint(28f, withAlpha(WHITE, 175))
                canvas.drawText(
                    ellipsize(song.artist, artistPaint, right - 170f - textLeft),
                    textLeft, rowTop + 94f, artistPaint,
                )
                canvas.drawText(
                    formatCompactDuration(song.listenedMs),
                    right - 44f,
                    rowTop + 63f,
                    paint(27f, MINT, align = Paint.Align.RIGHT),
                )
            }
        }

        // Top artists card (only when there is something to celebrate).
        if (artistsHeight > 0f) {
            drawCard(canvas, left, artistsTop, right, artistsTop + artistsHeight)
            canvas.drawText("年度歌手", left + 48f, artistsTop + 74f, paint(42f, WHITE, bold = true))
            stats.topArtists.take(3).forEachIndexed { index, artist ->
                val rowTop = artistsTop + 116f + index * 94f
                canvas.drawText(
                    "%02d".format(index + 1),
                    left + 48f,
                    rowTop + 56f,
                    paint(34f, AMBER, bold = true),
                )
                val namePaint = paint(38f, WHITE, bold = true)
                canvas.drawText(
                    ellipsize(artist.name, namePaint, right - 300f - (left + 136f)),
                    left + 136f, rowTop + 56f, namePaint,
                )
                canvas.drawText(
                    formatCompactDuration(artist.listenedMs),
                    right - 44f,
                    rowTop + 54f,
                    paint(28f, MINT, align = Paint.Align.RIGHT),
                )
            }
        }

        // Footer.
        val footerLineY = contentBottom + 104f
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(WHITE, 34)
            strokeWidth = 2f
        }
        canvas.drawLine(left, footerLineY, right, footerLineY, line)
        canvas.drawText(
            "听迹 · 只属于你的离线音乐时光",
            left,
            footerLineY + 56f,
            paint(27f, withAlpha(WHITE, 150)),
        )
        canvas.drawText(
            "生成于 ${LocalDate.now()}",
            right,
            footerLineY + 56f,
            paint(27f, withAlpha(WHITE, 150), align = Paint.Align.RIGHT),
        )
        return bitmap
    }

    private fun drawCard(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        val rect = RectF(left, top, right, bottom)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(WHITE, 18) }
        canvas.drawRoundRect(rect, 40f, 40f, fill)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(WHITE, 34)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, 40f, 40f, stroke)
    }

    private fun drawArtTile(canvas: Canvas, left: Float, top: Float, index: Int) {
        val palettes = arrayOf(
            intArrayOf(Color.rgb(43, 27, 77), Color.rgb(18, 59, 58)),
            intArrayOf(Color.rgb(77, 38, 60), Color.rgb(24, 39, 76)),
            intArrayOf(Color.rgb(23, 63, 74), Color.rgb(77, 55, 32)),
            intArrayOf(Color.rgb(50, 36, 84), Color.rgb(25, 69, 70)),
            intArrayOf(Color.rgb(74, 46, 36), Color.rgb(34, 46, 78)),
        )
        val colors = palettes[index % palettes.size]
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(left, top, left + 88f, top + 88f, colors[0], colors[1], Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(left, top, left + 88f, top + 88f), 22f, 22f, paint)
        val note = paint(42f, withAlpha(WHITE, 220), bold = true, align = Paint.Align.CENTER)
        canvas.drawText("♪", left + 44f, top + 58f, note)
    }

    private fun paint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = align
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (maxWidth <= 0f) return ""
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) end--
        return text.substring(0, end) + "…"
    }
}
