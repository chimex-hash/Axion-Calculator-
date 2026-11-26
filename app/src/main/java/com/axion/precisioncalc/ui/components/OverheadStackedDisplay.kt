package com.axion.precisioncalc.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.R
import com.axion.precisioncalc.ui.theme.LocalAxionPalette
import com.axion.precisioncalc.ui.theme.TabularExpressionStyle
import com.axion.precisioncalc.ui.theme.TabularPreviewStyle
import kotlinx.coroutines.delay

@Composable
fun OverheadStackedDisplay(
    expression: String,
    livePreview: String?,
    errorMessage: String?,
    previousExpression: String?,
    justEvaluated: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val scrollState = rememberScrollState()
    val clipboard = LocalClipboardManager.current
    var showCopied by remember { mutableStateOf(false) }

    LaunchedEffect(expression) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    LaunchedEffect(showCopied) {
        if (showCopied) {
            delay(1500)
            showCopied = false
        }
    }

    val copyableValue: String? = when {
        !livePreview.isNullOrBlank() -> livePreview
        justEvaluated && expression.isNotBlank() -> expression
        else -> null
    }

    val triggerCopy = {
        if (!copyableValue.isNullOrBlank()) {
            clipboard.setText(AnnotatedString(copyableValue))
            showCopied = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End
    ) {
        if (!previousExpression.isNullOrBlank()) {
            Text(
                text = previousExpression,
                color = palette.textMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f, fill = true)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    style = TabularExpressionStyle.copy(
                        color = if (expression.isEmpty()) palette.textMuted else palette.textPrimary,
                        textAlign = TextAlign.End
                    ),
                    softWrap = true,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { mod ->
                            if (justEvaluated && expression.isNotBlank()) {
                                mod.clickable { triggerCopy() }
                            } else mod
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = palette.keyBorder.copy(alpha = 0.6f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))

        when {
            !errorMessage.isNullOrBlank() -> {
                Text(
                    text = errorMessage,
                    color = palette.errorText,
                    fontSize = 16.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            copyableValue != null -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = triggerCopy,
                        shape = RoundedCornerShape(10.dp),
                        color = palette.keyDigitSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (showCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_result),
                                tint = palette.accentCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (showCopied) stringResource(R.string.copied_feedback) else "Copy",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Text(
                        text = if (!livePreview.isNullOrBlank()) "= $livePreview" else "= $copyableValue",
                        style = TabularPreviewStyle.copy(
                            color = palette.accentCyan,
                            textAlign = TextAlign.End
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { triggerCopy() }
                    )
                }
            }
            else -> {
                Text(
                    text = " ",
                    style = TabularPreviewStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
