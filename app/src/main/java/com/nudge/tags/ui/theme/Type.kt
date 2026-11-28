package com.nudge.tags.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.nudge.tags.R

// DM Sans para UI/cuerpo (13–16), Geist desde el subtítulo (18+), siempre en 500: el peso 500 es la firma del sistema.
val DmSans = FontFamily(Font(R.font.dm_sans_regular, FontWeight.Normal), Font(R.font.dm_sans_medium, FontWeight.Medium))
val Geist = FontFamily(
    Font(R.font.geist_regular, FontWeight.Normal),
    Font(R.font.geist_medium, FontWeight.Medium),
    Font(R.font.geist_semibold, FontWeight.SemiBold),
)

object T {
    val hero = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 44.sp, lineHeight = 44.sp, letterSpacing = (-0.035).em)
    val h1 = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 32.sp, lineHeight = 36.sp)
    val h2 = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 32.sp)
    val sub = TextStyle(fontFamily = Geist, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 27.sp)
    val body = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp)
    val bodyM = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp)
    val small = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.025.em)
    val cap = TextStyle(fontFamily = DmSans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 20.sp, letterSpacing = 0.33.sp)
}
