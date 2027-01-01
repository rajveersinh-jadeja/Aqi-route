package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

// Design Minis Glass (50% strength, 16dp corner) tokens
private val GlassTrackBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.11f),
        Color.White.copy(alpha = 0.03f)
    )
)
private val GlassPillBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.22f),
        Color.White.copy(alpha = 0.08f)
    )
)
private val GlassRimBrush = Brush.linearGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.55f),
        Color.White.copy(alpha = 0.12f),
        Color.White.copy(alpha = 0.35f)
    )
)
private val GlassDarkBase = Color(0xFF1A1B20).copy(alpha = 0.82f)
private val GlassDangerRed = Color(0xFFFF453A)
private val GlassGreenOn = Color(0xFF30D158)

/**
 * 1. Tabs (Segmented Control) — Glass 50%, Size L (48dp), Corner 16dp, Stretch 60%.
 * Leading edge arrives first (240ms), trailing edge catches up (240ms + 180ms).
 */
@Composable
fun DesignMinisTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    stretch: Float = 0.6f,
    speed: Float = 1.0f
) {
    if (options.isEmpty()) return
    var prevIndex by remember { mutableIntStateOf(selectedIndex) }
    val movingRight = selectedIndex >= prevIndex

    val fastMs = (240f / speed).roundToInt()
    val slowMs = ((240f + 300f * stretch.coerceIn(0f, 1f)) / speed).roundToInt()

    LaunchedEffect(selectedIndex) {
        prevIndex = selectedIndex
    }

    val leftFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat() / options.size,
        animationSpec = tween(durationMillis = if (movingRight) slowMs else fastMs, easing = FastOutSlowInEasing),
        label = "tabLeft"
    )
    val rightFraction by animateFloatAsState(
        targetValue = (selectedIndex + 1).toFloat() / options.size,
        animationSpec = tween(durationMillis = if (movingRight) fastMs else slowMs, easing = FastOutSlowInEasing),
        label = "tabRight"
    )

    Surface(
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        color = GlassDarkBase,
        border = BorderStroke(1.dp, GlassRimBrush)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(GlassTrackBrush)
                .padding(4.dp)
        ) {
            val totalWidth = maxWidth
            val pillLeft = totalWidth * leftFraction
            val pillWidth = (totalWidth * (rightFraction - leftFraction)).coerceAtLeast(24.dp)

            Box(
                modifier = Modifier
                    .offset(x = pillLeft)
                    .width(pillWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(GlassPillBrush)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Text Field — Glass 50%, Size M (52dp), Corner 16dp.
 * Floating label rests in the middle when empty/idle and lifts above on focus or input.
 * Includes clear (×) or password eye toggle, plus error message + sideways shake.
 */
@Composable
fun DesignMinisTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    errorMessage: String? = null,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    onSubmit: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(isError) {
        if (isError) {
            listOf(-10f, 8f, -6f, 4f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(65))
            }
        }
    }

    val lifted = focused || value.isNotEmpty()
    val labelOffsetY by animateDpAsState(
        targetValue = if (lifted) (-34).dp else 0.dp,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "tfLabelY"
    )
    val labelScale by animateFloatAsState(
        targetValue = if (lifted) 0.86f else 1f,
        animationSpec = tween(220),
        label = "tfLabelScale"
    )

    Column(
        modifier = modifier
            .padding(top = 20.dp, bottom = 18.dp)
            .graphicsLayer { translationX = shakeOffset.value }
    ) {
        Box(contentAlignment = Alignment.CenterStart) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                color = GlassDarkBase,
                border = BorderStroke(
                    1.dp,
                    if (isError) SolidColor(GlassDangerRed)
                    else if (focused) SolidColor(Color.White.copy(alpha = 0.45f))
                    else GlassRimBrush
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GlassTrackBrush)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { focused = it.isFocused },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(Color.White),
                        visualTransformation = if (isPassword && !showPassword) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
                            imeAction = if (onSubmit != null) ImeAction.Done else ImeAction.Default
                        ),
                        keyboardActions = KeyboardActions(onDone = { onSubmit?.invoke() })
                    )

                    if (isPassword) {
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else if (value.isNotEmpty()) {
                        IconButton(
                            onClick = { onValueChange("") },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = label,
                color = if (isError) GlassDangerRed else if (focused) Color.White else Color.White.copy(alpha = 0.62f),
                fontSize = 15.sp,
                fontWeight = if (lifted) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier
                    .padding(start = 14.dp)
                    .offset(y = labelOffsetY)
                    .scale(labelScale)
            )
        }

        if (isError && !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = GlassDangerRed,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }
    }
}

/**
 * 3. Toggle Switch — Glass 50%, Size L (56x34dp), Green (#30D158), Stretch 50%, Corner 17dp.
 * Knob stretches toward target side on press and springs across on release.
 */
@Composable
fun DesignMinisToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = if (checked) GlassGreenOn else Color(0xFF2C2C34),
        animationSpec = tween(250),
        label = "tgTrack"
    )
    val knobGrow by animateDpAsState(
        targetValue = if (pressed) 5.5.dp else 0.dp,
        animationSpec = tween(180),
        label = "tgGrow"
    )
    val knobOffset by animateDpAsState(
        targetValue = if (checked) (22.dp - knobGrow) else 0.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "tgOffset"
    )

    Surface(
        modifier = modifier
            .size(width = 56.dp, height = 34.dp)
            .clip(RoundedCornerShape(17.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onCheckedChange(!checked) },
        shape = RoundedCornerShape(17.dp),
        color = trackColor,
        border = BorderStroke(1.dp, GlassRimBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = knobOffset)
                    .size(width = 30.dp + knobGrow, height = 30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.White)
            )
        }
    }
}

/**
 * 4. Slider — Glass 50%, Size M (44dp), Corner 16dp, Stretch 50%.
 * Full-bar fill with dual-layer text (light over track, dark clipped to fill width)
 * and rubber-band stretch past ends.
 */
@Composable
fun DesignMinisSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    unit: String = "%",
    icon: ImageVector? = null
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var stretchPx by remember { mutableFloatStateOf(0f) }

    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(120),
        label = "slFraction"
    )
    val scaleX = 1f + (kotlin.math.abs(stretchPx) / 260f).coerceAtMost(0.08f)
    val scaleY = 1f - (kotlin.math.abs(stretchPx) / 260f).coerceAtMost(0.06f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
                translationX = stretchPx * 0.25f
            },
        shape = RoundedCornerShape(16.dp),
        color = GlassDarkBase,
        border = BorderStroke(1.dp, GlassRimBrush)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(GlassTrackBrush)
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        val p = (offset.x / size.width).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + p * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectDragGestures(
                        onDragEnd = { stretchPx = 0f },
                        onDragCancel = { stretchPx = 0f }
                    ) { change, _ ->
                        change.consume()
                        val rawP = change.position.x / size.width
                        val clamped = rawP.coerceIn(0f, 1f)
                        onValueChange(valueRange.start + clamped * span)
                        val over = if (rawP < 0f) rawP * size.width else if (rawP > 1f) (rawP - 1f) * size.width else 0f
                        stretchPx = if (over == 0f) 0f else sign(over) * 14f * (1f - exp(-kotlin.math.abs(over) / 120f))
                    }
                }
        ) {
            val fillWidth = maxWidth * animatedFraction
            val valueText = "${value.roundToInt()}$unit"

            // Fill bar
            Box(
                modifier = Modifier
                    .width(fillWidth)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.88f))
            )

            // Light text layer
            SliderFace(
                label = label,
                valueText = valueText,
                icon = icon,
                textColor = Color.White,
                mutedColor = Color.White.copy(alpha = 0.65f)
            )

            // Dark text layer clipped to fill width
            Box(
                modifier = Modifier
                    .width(fillWidth)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                Box(modifier = Modifier.width(this@BoxWithConstraints.maxWidth).fillMaxHeight()) {
                    SliderFace(
                        label = label,
                        valueText = valueText,
                        icon = icon,
                        textColor = Color(0xFF1C1C22),
                        mutedColor = Color(0xFF1C1C22).copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderFace(
    label: String,
    valueText: String,
    icon: ImageVector?,
    textColor: Color,
    mutedColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            color = mutedColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 5. Toast — Glass 50%, Corner 16dp, swipe-to-dismiss, action button.
 */
enum class DesignMinisToastType { SUCCESS, INFO, ERROR }

@Composable
fun DesignMinisToast(
    message: String,
    modifier: Modifier = Modifier,
    type: DesignMinisToastType = DesignMinisToastType.SUCCESS,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: () -> Unit = {}
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    val icon = when (type) {
        DesignMinisToastType.SUCCESS -> Icons.Filled.CheckCircle
        DesignMinisToastType.INFO -> Icons.Filled.Info
        DesignMinisToastType.ERROR -> Icons.Filled.Error
    }
    val iconTint = when (type) {
        DesignMinisToastType.SUCCESS -> GlassGreenOn
        DesignMinisToastType.INFO -> Color(0xFF0A84FF)
        DesignMinisToastType.ERROR -> GlassDangerRed
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(dragX.roundToInt(), 0) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (kotlin.math.abs(dragX) > 100f) onDismiss() else dragX = 0f
                    },
                    onDragCancel = { dragX = 0f }
                ) { _, dragAmount ->
                    dragX += dragAmount
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = GlassDarkBase,
        border = BorderStroke(1.dp, GlassRimBrush),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlassTrackBrush)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onAction()
                            onDismiss()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = actionLabel,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * 6. Copy Button — Glass 50%, Size L (48dp), Corner 16dp, Stays 1600ms.
 * Copies text to clipboard and morphs icon + label to "Copied".
 */
@Composable
fun DesignMinisCopyButton(
    textToCopy: String,
    modifier: Modifier = Modifier,
    label: String = "Copy link",
    doneLabel: String = "Copied",
    staysMs: Long = 1600L
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                clipboard.setText(AnnotatedString(textToCopy))
                copied = true
                scope.launch {
                    delay(staysMs)
                    copied = false
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = GlassDarkBase,
        border = BorderStroke(1.dp, GlassRimBrush)
    ) {
        Row(
            modifier = Modifier
                .background(GlassTrackBrush)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (copied) doneLabel else label,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * 7. Dropdown Menu — Glass 50%, Size L (48dp), Corner 16dp.
 */
@Composable
fun DesignMinisDropdownMenu(
    label: String,
    items: List<Pair<String, Boolean>>,
    onSelect: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "dmChevron"
    )

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable { expanded = !expanded },
            shape = RoundedCornerShape(16.dp),
            color = GlassDarkBase,
            border = BorderStroke(1.dp, GlassRimBrush)
        ) {
            Row(
                modifier = Modifier
                    .background(GlassTrackBrush)
                    .padding(start = 18.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.68f),
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = GlassDarkBase,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GlassRimBrush)
        ) {
            items.forEachIndexed { index, (itemLabel, isDanger) ->
                if (isDanger && index > 0) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = itemLabel,
                            color = if (isDanger) GlassDangerRed else Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(index, itemLabel)
                    }
                )
            }
        }
    }
}

/**
 * 8. Hold to Delete — Glass 50%, Size L (48dp), Hold 1200ms, Red fill, Corner 16dp.
 */
@Composable
fun DesignMinisHoldToDelete(
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Hold to delete",
    doneLabel: String = "Deleted",
    holdMs: Long = 1200L,
    staysMs: Long = 1600L
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var done by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(done) {
                detectTapGestures(
                    onPress = {
                        if (done) return@detectTapGestures
                        holding = true
                        val job = scope.launch {
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = holdMs.toInt())
                            )
                            if (progress.value >= 0.99f) {
                                done = true
                                onConfirmed()
                                delay(staysMs)
                                done = false
                                progress.snapTo(0f)
                            }
                        }
                        tryAwaitRelease()
                        holding = false
                        if (!done) {
                            job.cancel()
                            scope.launch {
                                progress.animateTo(0f, tween(280))
                            }
                        }
                    }
                )
            },
        shape = RoundedCornerShape(16.dp),
        color = GlassDarkBase,
        border = BorderStroke(1.dp, GlassRimBrush)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .background(GlassTrackBrush)
                .clipToBounds()
        ) {
            Box(
                modifier = Modifier
                    .width(maxWidth * progress.value)
                    .fillMaxHeight()
                    .background(GlassDangerRed.copy(alpha = 0.72f))
            )

            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (done) Icons.Filled.Check else Icons.Filled.Delete,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (done) doneLabel else label,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * 9. Accordion — Glass 50%, Size M (48dp row), One open at a time, Chevron, Corner 16dp.
 */
@Composable
fun DesignMinisAccordion(
    items: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    var openIndex by remember { mutableIntStateOf(-1) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = GlassDarkBase,
        border = BorderStroke(1.dp, GlassRimBrush)
    ) {
        Column(modifier = Modifier.background(GlassTrackBrush)) {
            items.forEachIndexed { index, (question, answer) ->
                if (index > 0) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                }
                val isOpen = openIndex == index
                val chevronRotation by animateFloatAsState(
                    targetValue = if (isOpen) 180f else 0f,
                    animationSpec = tween(280, easing = FastOutSlowInEasing),
                    label = "acChevron$index"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openIndex = if (isOpen) -1 else index }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = question,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (isOpen) "Collapse" else "Expand",
                            tint = Color.White.copy(alpha = 0.62f),
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(chevronRotation)
                        )
                    }

                    AnimatedVisibility(
                        visible = isOpen,
                        enter = expandVertically(tween(280)) + fadeIn(tween(220)),
                        exit = shrinkVertically(tween(280)) + fadeOut(tween(180))
                    ) {
                        Text(
                            text = answer,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
