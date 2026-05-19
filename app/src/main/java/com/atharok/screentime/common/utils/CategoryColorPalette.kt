package com.atharok.screentime.common.utils

import androidx.compose.ui.graphics.Color
import com.atharok.screentime.domain.entities.OTHERS_LABEL
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

object CategoryColorPalette {

    private const val PALETTE_LIGHTNESS = 0.65f
    private const val PALETTE_CHROMA = 0.14f

    val OTHERS_COLOR: Color by lazy { oklchToColor(0.65f, 0.04f, 0f) }  // near-neutral

    private fun oklchToColor(l: Float, c: Float, hDegrees: Float): Color {
        val hRad = Math.toRadians(hDegrees.toDouble())
        val a = (c * cos(hRad)).toFloat()
        val b = (c * sin(hRad)).toFloat()

        val lmsL = l + 0.3963377774f * a + 0.2158037573f * b
        val lmsM = l - 0.1055613458f * a - 0.0638541728f * b
        val lmsS = l - 0.0894841775f * a - 1.2914855480f * b

        val l3 = lmsL * lmsL * lmsL
        val m3 = lmsM * lmsM * lmsM
        val s3 = lmsS * lmsS * lmsS

        val r = (+4.0767416621f * l3 - 3.3077115913f * m3 + 0.2309699292f * s3).coerceIn(0f, 1f)
        val g = (-1.2684380046f * l3 + 2.6097574011f * m3 - 0.3413193965f * s3).coerceIn(0f, 1f)
        val bLin = (-0.0041960863f * l3 - 0.7034186147f * m3 + 1.7076147010f * s3).coerceIn(0f, 1f)

        return Color(linearToGamma(r), linearToGamma(g), linearToGamma(bLin))
    }

    private fun linearToGamma(x: Float): Float =
        if (x >= 0.0031308f) 1.055f * x.pow(1f / 2.4f) - 0.055f else 12.92f * x

    fun colorForCategory(categoryName: String): Color {
        if (categoryName == OTHERS_LABEL) return OTHERS_COLOR
        val hash = categoryName.hashCode()
        val hue = ((hash % 360) + 360) % 360
        return oklchToColor(PALETTE_LIGHTNESS, PALETTE_CHROMA, hue.toFloat())
    }
}
