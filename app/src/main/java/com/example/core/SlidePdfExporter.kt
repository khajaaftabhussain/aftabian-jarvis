package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.SlideDeck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Renders a generated SlideDeck into a widescreen 16:9 Riyadh Air–styled PDF file
 * and opens the Android share/print chooser.
 */
object SlidePdfExporter {
    private const val PAGE_W = 960
    private const val PAGE_H = 540

    suspend fun exportAndShare(context: Context, deck: SlideDeck): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val doc = PdfDocument()
                val bgPaint = Paint().apply { color = Color.parseColor("#0D061F") }
                val cardPaint = Paint().apply { color = Color.parseColor("#180C36") }
                val goldPaint = Paint().apply {
                    color = Color.parseColor("#E4B56F")
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                val accentBarPaint = Paint().apply { color = Color.parseColor("#A78BFA") }

                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#F8F7FC")
                    textSize = 30f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val kickerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#E4B56F")
                    textSize = 14f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D5CCE8")
                    textSize = 18f
                }
                val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#B8AED6")
                    textSize = 12f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                }

                // Cover slide
                run {
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
                    val c = page.canvas
                    c.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), bgPaint)
                    c.drawRoundRect(RectF(40f, 40f, PAGE_W - 40f, PAGE_H - 40f), 24f, 24f, cardPaint)
                    c.drawRoundRect(RectF(40f, 40f, PAGE_W - 40f, PAGE_H - 40f), 24f, 24f, goldPaint)
                    c.drawRect(88f, 150f, 148f, 156f, accentBarPaint)
                    c.drawText("AFTABIAN JARVIS • PRESENTATION DECK", 88f, 134f, kickerPaint)

                    val coverTitle = StaticLayout.Builder.obtain(
                        deck.topic, 0, deck.topic.length, titlePaint, PAGE_W - 180
                    ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
                    c.save()
                    c.translate(88f, 190f)
                    coverTitle.draw(c)
                    c.restore()

                    val subLayout = StaticLayout.Builder.obtain(
                        deck.subtitle, 0, deck.subtitle.length, bodyPaint, PAGE_W - 180
                    ).build()
                    c.save()
                    c.translate(88f, 290f)
                    subLayout.draw(c)
                    c.restore()

                    doc.finishPage(page)
                }

                // Content slides
                deck.slides.forEachIndexed { idx, slide ->
                    val page = doc.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, idx + 2).create()
                    )
                    val c = page.canvas
                    c.drawRect(0f, 0f, PAGE_W.toFloat(), PAGE_H.toFloat(), bgPaint)
                    c.drawRoundRect(RectF(36f, 36f, PAGE_W - 36f, PAGE_H - 36f), 20f, 20f, cardPaint)
                    c.drawRoundRect(RectF(36f, 36f, PAGE_W - 36f, PAGE_H - 36f), 20f, 20f, goldPaint)

                    c.drawText("SLIDE ${idx + 1} OF ${deck.slides.size}", 72f, 82f, kickerPaint)
                    val tLayout = StaticLayout.Builder.obtain(
                        slide.title, 0, slide.title.length, titlePaint, PAGE_W - 144
                    ).build()
                    c.save()
                    c.translate(72f, 102f)
                    tLayout.draw(c)
                    c.restore()

                    var y = 112f + tLayout.height + 24f
                    slide.bullets.forEach { bullet ->
                        val text = "• $bullet"
                        val bLayout = StaticLayout.Builder.obtain(
                            text, 0, text.length, bodyPaint, PAGE_W - 156
                        ).build()
                        if (y + bLayout.height < PAGE_H - 110f) {
                            c.save()
                            c.translate(80f, y)
                            bLayout.draw(c)
                            c.restore()
                            y += bLayout.height + 12f
                        }
                    }

                    if (slide.speakerNotes.isNotBlank()) {
                        val noteText = "Speaker notes: ${slide.speakerNotes}"
                        val nLayout = StaticLayout.Builder.obtain(
                            noteText, 0, noteText.length, notePaint, PAGE_W - 144
                        ).build()
                        c.save()
                        c.translate(72f, (PAGE_H - 92f).coerceAtMost(PAGE_H - 52f - nLayout.height))
                        nLayout.draw(c)
                        c.restore()
                    }
                    doc.finishPage(page)
                }

                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val safeName = deck.topic.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "slides" }
                val outFile = File(dir, "${safeName}.pdf")
                outFile.outputStream().use { doc.writeTo(it) }
                doc.close()

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, deck.topic)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Export presentation PDF").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                outFile
            }
        }
}
