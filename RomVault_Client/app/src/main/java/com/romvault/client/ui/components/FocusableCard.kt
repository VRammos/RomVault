package com.romvault.client.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.romvault.client.ui.theme.BackgroundObsidian
import com.romvault.client.ui.theme.CardBackgroundGlass
import com.romvault.client.ui.theme.CardBorderGlass
import com.romvault.client.ui.theme.CyanPrimary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onContextMenu: (() -> Unit)? = onLongClick,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = CardBackgroundGlass,
    unfocusedBorderColor: Color = CardBorderGlass,
    focusedBorderColor: Color = CyanPrimary,
    borderWidth: Dp = 1.5.dp,
    content: @Composable () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 150),
        label = "card_scale"
    )

    val currentBorderColor = if (isFocused) focusedBorderColor else unfocusedBorderColor
    val currentBorderWidth = if (isFocused) 2.5.dp else borderWidth

    Surface(
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (isFocused && onContextMenu != null) {
                    if (event.key == Key.ButtonX || event.key == Key.ButtonY || event.key == Key.X || event.key == Key.Y) {
                        onContextMenu()
                        true
                    } else false
                } else false
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .focusable(),
        shape = shape,
        color = containerColor,
        border = BorderStroke(currentBorderWidth, currentBorderColor)
    ) {
        content()
    }
}

@Composable
fun FocusableActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = CyanPrimary,
    contentColor: Color = BackgroundObsidian,
    focusedBorderColor: Color = Color.White.copy(alpha = 0.95f),
    content: @Composable RowScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        animationSpec = tween(durationMillis = 150),
        label = "btn_scale"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = if (isFocused) BorderStroke(2.5.dp, focusedBorderColor) else null,
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(),
        content = content
    )
}

@Composable
fun FocusableOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusedBorderColor: Color = Color.White.copy(alpha = 0.95f),
    content: @Composable RowScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1.0f,
        animationSpec = tween(durationMillis = 150),
        label = "outlined_btn_scale"
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) focusedBorderColor else CardBorderGlass
        ),
        modifier = modifier
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable(),
        content = content
    )
}
