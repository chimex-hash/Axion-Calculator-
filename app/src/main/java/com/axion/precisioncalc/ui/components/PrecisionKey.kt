package com.axion.precisioncalc.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.ui.theme.LocalAxionPalette

enum class KeyVariant {
    DIGIT, SCIENTIFIC, OPERATOR, UTILITY, PRIMARY_EQUALS, ACTIVE_TOGGLE
}

@Composable
fun PrecisionKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KeyVariant = KeyVariant.DIGIT,
    hapticsEnabled: Boolean = true,
    contentDesc: String = label,
    fontSize: TextUnit? = null
) {
    val palette = LocalAxionPalette.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "keyScale"
    )

    val containerColor: Color
    val contentColor: Color
    val borderColor: Color
    val resolvedFontSize: TextUnit
    val resolvedWeight: FontWeight
    val elevation = if (palette.isDark) 2.dp else 3.dp

    when (variant) {
        KeyVariant.DIGIT -> {
            containerColor = palette.keyDigitSurface
            contentColor = palette.textPrimary
            borderColor = palette.keyBorder
            resolvedFontSize = fontSize ?: 21.sp
            resolvedWeight = FontWeight.Bold
        }
        KeyVariant.SCIENTIFIC -> {
            containerColor = palette.keySciSurface
            contentColor = palette.textSecondary
            borderColor = palette.keyBorder
            resolvedFontSize = fontSize ?: 14.sp
            resolvedWeight = FontWeight.Medium
        }
        KeyVariant.OPERATOR -> {
            containerColor = palette.keyOperatorSurface
            contentColor = palette.accentCyan
            borderColor = palette.keyOperatorBorder
            resolvedFontSize = fontSize ?: 22.sp
            resolvedWeight = FontWeight.Bold
        }
        KeyVariant.UTILITY -> {
            containerColor = palette.keySciSurface
            contentColor = palette.errorText
            borderColor = palette.keyBorder
            resolvedFontSize = fontSize ?: 18.sp
            resolvedWeight = FontWeight.Bold
        }
        KeyVariant.PRIMARY_EQUALS -> {
            containerColor = palette.keyPrimaryEquals
            contentColor = palette.keyPrimaryEqualsText
            borderColor = palette.keyPrimaryEquals
            resolvedFontSize = fontSize ?: 22.sp
            resolvedWeight = FontWeight.Bold
        }
        KeyVariant.ACTIVE_TOGGLE -> {
            containerColor = palette.accentCyan.copy(alpha = if (palette.isDark) 0.18f else 0.14f)
            contentColor = palette.accentCyan
            borderColor = palette.accentCyan
            resolvedFontSize = fontSize ?: 14.sp
            resolvedWeight = FontWeight.SemiBold
        }
    }

    Surface(
        onClick = {
            if (hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = contentDesc },
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (variant == KeyVariant.PRIMARY_EQUALS) 6.dp else elevation,
        interactionSource = interactionSource
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = resolvedFontSize,
                fontWeight = resolvedWeight,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}
