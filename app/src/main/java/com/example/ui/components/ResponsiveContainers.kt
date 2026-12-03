package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

object QiloResponsiveTokens {
    val AuthFormMaxWidth: Dp = 420.dp
    val AccountGridMaxWidth: Dp = 520.dp
    val PinKeypadMaxWidth: Dp = 300.dp
    val PinDialogMaxWidth: Dp = 420.dp
    val DialogStandardMaxWidth: Dp = 500.dp
    val DialogWideMaxWidth: Dp = 540.dp
    val DialogExtraWideMaxWidth: Dp = 560.dp
    val BottomSheetMaxWidth: Dp = 520.dp
    val MainContentMaxWidth: Dp = 960.dp
}

val QiloDialogProperties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false)

/**
 * Applies bounded dialog width AFTER outer margin padding and BEFORE fillMaxWidth()
 * so Compose constrains the dialog surface cleanly to [maxWidth] on tablets while
 * filling the available padded width on phones.
 */
fun Modifier.qiloDialogBounds(
    maxWidth: Dp = QiloResponsiveTokens.DialogStandardMaxWidth,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 20.dp
): Modifier = this
    .padding(horizontal = horizontalPadding, vertical = verticalPadding)
    .widthIn(max = maxWidth)
    .fillMaxWidth()

/**
 * Bounds and centers wide content containers (e.g., Auth forms, Account grids,
 * Main screen contents up to 960.dp) without stretching edge-to-edge on tablets.
 */
fun Modifier.qiloBoundedWidth(
    maxWidth: Dp = QiloResponsiveTokens.MainContentMaxWidth
): Modifier = this
    .widthIn(max = maxWidth)
    .fillMaxWidth()

@Composable
fun CenteredMaxWidthContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = QiloResponsiveTokens.MainContentMaxWidth,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = contentAlignment
    ) {
        Box(
            modifier = Modifier.qiloBoundedWidth(maxWidth),
            content = content
        )
    }
}
