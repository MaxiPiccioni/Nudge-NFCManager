package com.nudge.tags.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nudge.tags.R
import com.nudge.tags.ui.theme.LocalPal

/** Logo de Nudge. Azul de marca sobre fondo claro; blanco sobre oscuro o sobre el degradé del hero. */
@Composable
fun NudgeLogo(modifier: Modifier = Modifier, height: Dp = 40.dp, white: Boolean = LocalPal.current.dark) {
    Image(
        painterResource(if (white) R.drawable.nudge_logo_white else R.drawable.nudge_logo),
        contentDescription = "Nudge",
        modifier = modifier.height(height),
    )
}
