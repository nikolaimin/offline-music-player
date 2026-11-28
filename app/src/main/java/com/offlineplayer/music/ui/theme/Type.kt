package com.offlineplayer.music.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.offlineplayer.music.R

/**
 * Типографика PLANIX.
 *
 * Manrope — основной шрифт интерфейса (заголовки, названия, исполнители, кнопки).
 * Inter — вспомогательный (время воспроизведения и компактная техническая информация).
 * Оба шрифта под лицензией SIL OFL (тексты в assets/licenses). Файлы урезаны до латиницы
 * и кириллицы, поэтому весят около 40 КБ каждый; наличие русских букв проверено в самих файлах.
 */
val ManropeFamily = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold)
)

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium)
)

/** Названия треков, плейлистов и заголовки. */
val TrackTitleFont = ManropeFamily

/** Время воспроизведения и второстепенная информация. */
val SecondaryFont = InterFamily

/** Стиль по умолчанию для любого текста, у которого шрифт не задан явно. */
val BaseTextStyle = TextStyle(
    fontFamily = ManropeFamily,
    fontWeight = FontWeight.Normal,
    letterSpacing = 0.sp
)

private fun style(weight: FontWeight, size: Int, line: Int, family: FontFamily = ManropeFamily) =
    TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = 0.sp
    )

val AppTypography = Typography(
    displayLarge = style(FontWeight.Medium, 57, 64),
    displayMedium = style(FontWeight.Medium, 45, 52),
    displaySmall = style(FontWeight.Medium, 36, 44),
    headlineLarge = style(FontWeight.Medium, 32, 40),
    headlineMedium = style(FontWeight.Medium, 28, 36),
    headlineSmall = style(FontWeight.Medium, 24, 32),
    titleLarge = style(FontWeight.Medium, 22, 28),
    titleMedium = style(FontWeight.Medium, 16, 24),
    titleSmall = style(FontWeight.Medium, 14, 20),
    bodyLarge = style(FontWeight.Normal, 16, 24),
    bodyMedium = style(FontWeight.Normal, 14, 20),
    bodySmall = style(FontWeight.Normal, 12, 16),
    labelLarge = style(FontWeight.Medium, 14, 20),
    labelMedium = style(FontWeight.Medium, 12, 16),
    labelSmall = style(FontWeight.Medium, 11, 16)
)
