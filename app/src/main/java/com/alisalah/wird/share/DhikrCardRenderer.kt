package com.alisalah.wird.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.alisalah.wird.R
import com.alisalah.wird.data.model.WirdPalette
import java.io.File

object DhikrCardRenderer {

    private data class CardColors(
        val bg: Int,
        val surface: Int,
        val border: Int,
        val accent: Int,
        val primaryText: Int,
        val secondaryText: Int
    )

    private fun colorsFor(palette: WirdPalette, isDark: Boolean): CardColors {
        return when (palette) {
            WirdPalette.SAKINA -> if (isDark) {
                CardColors(0xFF101513.toInt(), 0xFF171E1B.toInt(), 0xFF2B3631.toInt(), 0xFF7ECBA9.toInt(), 0xFFEDEBE6.toInt(), 0xFFA1ABA5.toInt())
            } else {
                CardColors(0xFFF7F5F0.toInt(), 0xFFEFECE4.toInt(), 0xFFD8D2C5.toInt(), 0xFF1B5E4A.toInt(), 0xFF1C1F1D.toInt(), 0xFF5A625E.toInt())
            }
            WirdPalette.MIDAD -> if (isDark) {
                CardColors(0xFF09090B.toInt(), 0xFF131316.toInt(), 0xFF27272C.toInt(), 0xFFD4B37A.toInt(), 0xFFFAFAFA.toInt(), 0xFFA1A1AA.toInt())
            } else {
                CardColors(0xFFFAF9F6.toInt(), 0xFFF1EFEA.toInt(), 0xFFDDD9D0.toInt(), 0xFF18181B.toInt(), 0xFF111113.toInt(), 0xFF5C5C63.toInt())
            }
            WirdPalette.SAHAR -> if (isDark) {
                CardColors(0xFF0D131C.toInt(), 0xFF141D29.toInt(), 0xFF273447.toInt(), 0xFFD8B68A.toInt(), 0xFFEEF0F4.toInt(), 0xFF98A6B8.toInt())
            } else {
                CardColors(0xFFF6F4EF.toInt(), 0xFFECE8DF.toInt(), 0xFFD5CFC2.toInt(), 0xFF243B55.toInt(), 0xFF18222F.toInt(), 0xFF566170.toInt())
            }
        }
    }

    fun shareAsImage(
        context: Context,
        title: String,
        body: String,
        source: String,
        isQuran: Boolean,
        palette: WirdPalette,
        isDark: Boolean
    ) {
        val width = 1080
        val colors = colorsFor(palette, isDark)
        val uiFont = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_semibold) ?: Typeface.DEFAULT_BOLD
        val uiRegular = ResourcesCompat.getFont(context, R.font.ibm_plex_sans_arabic_regular) ?: Typeface.DEFAULT
        val bodyFont = ResourcesCompat.getFont(
            context,
            if (isQuran) R.font.amiri_quran else R.font.amiri_regular
        ) ?: Typeface.SERIF

        val horizontalPadding = 110
        val contentWidth = width - horizontalPadding * 2

        val bodySize = when {
            body.length > 420 -> 38f
            body.length > 240 -> 44f
            body.length > 120 -> 52f
            else -> 60f
        }

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primaryText
            textSize = bodySize
            typeface = bodyFont
        }
        val bodyLayout = StaticLayout.Builder.obtain(body, 0, body.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(16f, 1.38f)
            .build()

        val sourcePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.secondaryText
            textSize = 28f
            typeface = uiRegular
        }
        val sourceLayout = StaticLayout.Builder.obtain(source, 0, source.length, sourcePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.25f)
            .build()

        val height = (bodyLayout.height + sourceLayout.height + 520).coerceAtLeast(1350)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Calm background + soft inner sheet
        canvas.drawColor(colors.bg)
        val cardRect = RectF(56f, 56f, width - 56f, height - 56f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.surface
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.border
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, borderPaint)

        // Subtle header title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.accent
            textSize = 34f
            typeface = uiFont
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title, width / 2f, 168f, titlePaint)

        // Thin calm divider line
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.accent
            alpha = 110
            strokeWidth = 3f
        }
        canvas.drawLine(width / 2f - 64f, 206f, width / 2f + 64f, 206f, linePaint)

        // Main Dhikr / Quran text centered vertically
        val bodyTop = 260f + ((height - 520 - bodyLayout.height - sourceLayout.height) / 2f).coerceAtLeast(0f)
        canvas.save()
        canvas.translate(horizontalPadding.toFloat(), bodyTop)
        bodyLayout.draw(canvas)
        canvas.restore()

        // Source attribution
        val sourceTop = bodyTop + bodyLayout.height + 52f
        canvas.save()
        canvas.translate(horizontalPadding.toFloat(), sourceTop)
        sourceLayout.draw(canvas)
        canvas.restore()

        // Minimalist signature footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.accent
            textSize = 30f
            typeface = uiFont
            textAlign = Paint.Align.CENTER
        }
        val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, Color.red(colors.secondaryText), Color.green(colors.secondaryText), Color.blue(colors.secondaryText))
            textSize = 22f
            typeface = uiRegular
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("وِرد", width / 2f, height - 134f, footerPaint)
        canvas.drawText("رفيق الذكر اليومي", width / 2f, height - 98f, footerSubPaint)

        val outDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(outDir, "wird_card_${System.currentTimeMillis()}.png")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "$title\n\n$body\n\n$source\n— تطبيق وِرد")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "مشاركة البطاقة"))
    }

    fun shareAsText(context: Context, title: String, body: String, source: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$title\n\n$body\n\nالمصدر: $source\n— وِرد (رفيق الذكر اليومي)")
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الذكر"))
    }
}
