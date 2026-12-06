package com.example.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted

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
 * Locks tablet landscape layout whenever the device window width is >= 840dp
 * (covering 1920x1080@280, 1600x900@240, 1280x720@240, and 960x540@160)
 * regardless of short screen heights (480dp-540dp).
 */
@Composable
fun qiloIsPortraitLayout(
    availableWidth: Dp,
    availableHeight: Dp
): Boolean {
    val configuration = LocalConfiguration.current
    if (availableWidth <= 0.dp || availableHeight <= 0.dp) {
        return if (configuration.screenWidthDp >= 840) {
            false
        } else {
            configuration.screenHeightDp > configuration.screenWidthDp || configuration.screenWidthDp < 600
        }
    }
    val safeWidth = availableWidth.coerceAtLeast(1.dp)
    val safeHeight = availableHeight.coerceAtLeast(1.dp)
    val isTabletLandscapeWidth = configuration.screenWidthDp >= 840 && safeWidth >= 600.dp
    return if (isTabletLandscapeWidth) false else (safeHeight > safeWidth || safeWidth < 600.dp)
}

fun qiloSafeGridColumns(
    availableWidth: Dp,
    minCellWidth: Dp = 140.dp,
    minColumns: Int = 1,
    maxColumns: Int = 4
): Int {
    val safeMinCol = minColumns.coerceAtLeast(1)
    val safeMaxCol = maxColumns.coerceAtLeast(safeMinCol)
    val safeWidth = availableWidth.coerceAtLeast(1.dp)
    val safeCell = minCellWidth.coerceAtLeast(1.dp)
    return (safeWidth / safeCell).toInt().coerceIn(safeMinCol, safeMaxCol)
}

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
    .padding(
        horizontal = horizontalPadding.coerceAtLeast(0.dp),
        vertical = verticalPadding.coerceAtLeast(0.dp)
    )
    .widthIn(min = 1.dp, max = maxWidth.coerceAtLeast(1.dp))
    .fillMaxWidth()

/**
 * Bounds and centers wide content containers (e.g., Auth forms, Account grids,
 * Main screen contents up to 960.dp) without stretching edge-to-edge on tablets.
 */
fun Modifier.qiloBoundedWidth(
    maxWidth: Dp = QiloResponsiveTokens.MainContentMaxWidth
): Modifier = this
    .widthIn(min = 1.dp, max = maxWidth.coerceAtLeast(1.dp))
    .fillMaxWidth()

@Composable
fun CenteredMaxWidthContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = QiloResponsiveTokens.MainContentMaxWidth,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    val safeMaxWidth = maxWidth.coerceAtLeast(1.dp)
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = contentAlignment
    ) {
        Box(
            modifier = Modifier.qiloBoundedWidth(safeMaxWidth),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiloCompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    shape: Shape = RoundedCornerShape(10.dp),
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedLabelColor = EmeraldPrimary,
        unfocusedLabelColor = InkMuted,
        focusedTextColor = InkDark,
        unfocusedTextColor = InkDark,
        cursorColor = EmeraldPrimary
    ),
    textStyle: TextStyle? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    if (!isCompact) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            prefix = prefix,
            suffix = suffix,
            supportingText = supportingText,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            enabled = enabled,
            readOnly = readOnly,
            isError = isError,
            shape = shape,
            colors = colors,
            textStyle = textStyle ?: LocalTextStyle.current,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = modifier
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val resolvedTextStyle = (textStyle ?: LocalTextStyle.current.copy(fontSize = 12.5.sp)).copy(
        color = if (enabled) (textStyle?.color ?: InkDark) else InkMuted
    )

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = resolvedTextStyle,
        cursorBrush = SolidColor(EmeraldPrimary),
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interactionSource,
        modifier = modifier.then(
            if (singleLine) {
                Modifier.defaultMinSize(minHeight = 38.dp)
            } else {
                Modifier.defaultMinSize(minHeight = 52.dp)
            }
        ),
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = innerTextField,
                enabled = enabled,
                singleLine = singleLine,
                visualTransformation = visualTransformation,
                interactionSource = interactionSource,
                isError = isError,
                label = label?.let { labelComposable ->
                    { ProvideTextStyle(TextStyle(fontSize = 11.sp), content = labelComposable) }
                },
                placeholder = placeholder?.let { placeholderComposable ->
                    { ProvideTextStyle(TextStyle(fontSize = 11.5.sp, color = InkMuted), content = placeholderComposable) }
                },
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                prefix = prefix,
                suffix = suffix,
                supportingText = supportingText?.let { supportComposable ->
                    { ProvideTextStyle(TextStyle(fontSize = 10.sp), content = supportComposable) }
                },
                colors = colors,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = enabled,
                        isError = isError,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = shape,
                        focusedBorderThickness = 1.5.dp,
                        unfocusedBorderThickness = 1.dp
                    )
                }
            )
        }
    )
}
