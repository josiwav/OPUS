// Type.kt

package com.mochyy.mochymusic.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R

// BitChord 7709344 uses a lighter cut for weights 500 through 800.
internal val BundledSfDisplay = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.Normal),
    Font(R.font.sf_pro_display_regular, FontWeight.Medium),
    Font(R.font.sf_pro_display_medium, FontWeight.SemiBold),
    Font(R.font.sf_pro_display_semibold, FontWeight.Bold),
    Font(R.font.sf_pro_display_bold, FontWeight.ExtraBold),
)

internal val BundledSfDisplayClassic = FontFamily(
    Font(R.font.sf_pro_display_regular, FontWeight.Normal),
    Font(R.font.sf_pro_display_medium, FontWeight.Medium),
    Font(R.font.sf_pro_display_semibold, FontWeight.SemiBold),
    Font(R.font.sf_pro_display_bold, FontWeight.Bold),
    Font(R.font.sf_pro_display_heavy, FontWeight.ExtraBold),
)

internal val BundledDisplay = FontFamily(
    Font(R.font.inter_display_light, FontWeight.Light),
    Font(R.font.inter_display_regular, FontWeight.Normal),
    Font(R.font.inter_display_regular, FontWeight.Medium),
    Font(R.font.inter_display_medium, FontWeight.SemiBold),
    Font(R.font.inter_display_semibold, FontWeight.Bold),
    Font(R.font.inter_display_bold, FontWeight.ExtraBold),
    Font(R.font.inter_display_extrabold, FontWeight.Black),
)

internal val BundledDisplayClassic = FontFamily(
    Font(R.font.inter_display_light, FontWeight.Light),
    Font(R.font.inter_display_regular, FontWeight.Normal),
    Font(R.font.inter_display_medium, FontWeight.Medium),
    Font(R.font.inter_display_semibold, FontWeight.SemiBold),
    Font(R.font.inter_display_bold, FontWeight.Bold),
    Font(R.font.inter_display_extrabold, FontWeight.ExtraBold),
)

internal val BundledInter = FontFamily(
    Font(R.font.inter_thin, FontWeight.Thin),
    Font(R.font.inter_extralight, FontWeight.ExtraLight),
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

// only swapped in when the user explicitly turns on bold for inter so stock screens stay identical
internal val InterBoldOverride = FontFamily(
    Font(R.font.inter_thin, FontWeight.Thin),
    Font(R.font.inter_extralight, FontWeight.ExtraLight),
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

internal val BundledBbhBartle = FontFamily(
    Font(R.font.bbh_bartle_regular, FontWeight.Normal),
)

/** a look module's font, standing in for inter across the app while that look is on; null is inter */
object LookFont {
    var family: FontFamily? by mutableStateOf(null)
}

// read during composition so look changes and global font picks update direct fontfamily call sites
val InterFontFamily: FontFamily
    get() = AppFonts.resolvedFor(FontRole.GLOBAL).family

// caches a base style per role by pointer check so reading it on every recomposition allocates nothing
internal class RoleTextStyle(
    private val role: FontRole,
    rawBase: TextStyle,
) {
    private val base = if (rawBase.fontFamily == null) rawBase.copy(fontFamily = BundledInter) else rawBase
    @Volatile private var lastResolved: ResolvedRoleFont? = null
    @Volatile private var cached: TextStyle = base

    fun current(): TextStyle {
        val resolved = AppFonts.resolvedFor(role)
        if (resolved === lastResolved) return cached
        val next = resolved.applyTo(base)
        lastResolved = resolved
        cached = next
        return next
    }
}

internal fun headingTextStyle(base: TextStyle): RoleTextStyle = RoleTextStyle(FontRole.HEADING, base)

internal fun subheadingTextStyle(base: TextStyle): RoleTextStyle = RoleTextStyle(FontRole.SUBHEADING, base)

internal fun globalTextStyle(base: TextStyle): RoleTextStyle = RoleTextStyle(FontRole.GLOBAL, base)

private val GlobalFontWeight = FontWeight.SemiBold
private val GlobalLetterSpacing = (-0.05).em

/** the app's text styles in [font], kept for callers that pass a single family */
fun appTypography(font: FontFamily): Typography {
    val single = ResolvedRoleFont(fontId = BuiltinInterId, family = font, isDefaultInter = font === BundledInter)
    return appTypography(ResolvedFonts(heading = single, subheading = single, global = single))
}

/** the app's text styles with heading, subheading, and global roles applied */
internal fun appTypography(resolved: ResolvedFonts): Typography {
    fun heading(sizeSp: Int, lineSp: Int) = resolved.heading.applyTo(
        TextStyle(
            fontFamily = resolved.heading.family,
            fontWeight = GlobalFontWeight,
            fontSize = sizeSp.sp,
            lineHeight = lineSp.sp,
            letterSpacing = GlobalLetterSpacing,
        ),
    )

    fun subheading(sizeSp: Int, lineSp: Int) = resolved.subheading.applyTo(
        TextStyle(
            fontFamily = resolved.subheading.family,
            fontWeight = GlobalFontWeight,
            fontSize = sizeSp.sp,
            lineHeight = lineSp.sp,
            letterSpacing = GlobalLetterSpacing,
        ),
    )

    fun body(sizeSp: Int, lineSp: Int) = resolved.global.applyTo(
        TextStyle(
            fontFamily = resolved.global.family,
            fontWeight = GlobalFontWeight,
            fontSize = sizeSp.sp,
            lineHeight = lineSp.sp,
            letterSpacing = GlobalLetterSpacing,
        ),
    )

    // Change the scale only for roles that actually use the new face.
    fun display(role: ResolvedRoleFont, original: TextStyle, size: Int, weight: FontWeight, spacing: Double): TextStyle {
        val tracking = when (role.displayStyle) {
            DisplayStyle.DEFAULT -> spacing.toFloat()
            DisplayStyle.CLASSIC -> classicSpacing(size, weight)
            null -> return original
        }
        return role.applyTo(original.copy(
            fontWeight = weight, fontSize = size.sp, lineHeight = (size + 6).sp,
            letterSpacing = tracking.sp,
        ))
    }

    return Typography(
        displayLarge = display(resolved.heading, heading(57, 64), 34, FontWeight.ExtraBold, -0.5),
        displayMedium = display(resolved.heading, heading(45, 52), 32, FontWeight.ExtraBold, -0.45),
        displaySmall = display(resolved.heading, heading(36, 44), 30, FontWeight.ExtraBold, -0.4),
        headlineLarge = display(resolved.heading, heading(32, 40), 30, FontWeight.ExtraBold, -0.4),
        headlineMedium = display(resolved.heading, heading(28, 36), 22, FontWeight.Bold, -0.25),
        headlineSmall = display(resolved.heading, heading(24, 32), 21, FontWeight.Bold, -0.2),
        titleLarge = display(resolved.heading, heading(22, 28), 20, FontWeight.Bold, -0.2),
        titleMedium = display(resolved.subheading, subheading(16, 24), 16, FontWeight.SemiBold, 0.05),
        titleSmall = display(resolved.subheading, subheading(14, 20), 14, FontWeight.SemiBold, 0.2),
        bodyLarge = display(resolved.global, body(16, 24), 16, FontWeight.Normal, 0.2),
        bodyMedium = display(resolved.global, body(14, 20), 14, FontWeight.Normal, 0.3),
        bodySmall = display(resolved.global, body(12, 16), 12, FontWeight.Normal, 0.3),
        labelLarge = display(resolved.global, body(14, 20), 14, FontWeight.SemiBold, 0.2),
        labelMedium = display(resolved.global, body(12, 16), 12, FontWeight.SemiBold, 0.25),
        labelSmall = display(resolved.global, body(11, 16), 11, FontWeight.SemiBold, 0.3),
    )
}
