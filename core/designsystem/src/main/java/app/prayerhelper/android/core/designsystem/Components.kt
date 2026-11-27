package app.prayerhelper.android.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------------------------
// Press feedback, cards, buttons, badges, segmented control, ring, loading and empty states.
// Everything uses the theme's colours, shapes and Poppins type, and the motion tokens in PhMotion.
// ---------------------------------------------------------------------------------------------

/** A gentle press: the control settles to 97% while held and returns. No movement when reduced motion is on. */
fun Modifier.phPress(source: MutableInteractionSource, pressedScale: Float = 0.97f): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = phTween(PhMotion.Quick, reduced = reduced),
        label = "press",
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * The basic container: a warm cream card with 28dp corners and a soft shadow, no border. With [onClick] it is
 * one tappable control that settles slightly when pressed. [containerColor] tints it; [border] adds an edge.
 */
@Composable
fun PhCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    border: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = PhCardShape
    val stroke = if (border.isSpecified) BorderStroke(1.dp, border) else null
    if (onClick == null) {
        Surface(modifier, shape = shape, color = containerColor, shadowElevation = 3.dp, border = stroke) {
            Column(content = content)
        }
    } else {
        val source = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.phPress(source, 0.98f),
            shape = shape,
            color = containerColor,
            shadowElevation = 3.dp,
            border = stroke,
            interactionSource = source,
        ) { Column(content = content) }
    }
}

/** The card corner used everywhere: 28dp. */
val PhCardShape = RoundedCornerShape(28.dp)

/** The main action: a sunrise-yellow pill with dark text, at least 56dp tall. */
@Composable
fun PhButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp).phPress(source),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = PrayerHelperTheme.extras.sand,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        interactionSource = source,
        content = content,
    )
}

/** A quieter action: a cream pill with a soft shadow and dark text. */
@Composable
fun PhSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp).phPress(source),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = PrayerHelperTheme.extras.sand,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp, pressedElevation = 1.dp),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        interactionSource = source,
        content = content,
    )
}

/** A text action in dark ink, at least 48dp tall. */
@Composable
fun PhTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    TextButton(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 48.dp).phPress(source, 0.96f),
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        interactionSource = source,
        content = content,
    )
}

/** Tone of a [PhBadge]. Gold (the sunrise yellow) is for answered prayers and completed moments. */
enum class PhTone { Accent, Gold, Silver }

/** A small pill label ("Answered", "Completed", "Open"). Its words carry the meaning, not just its colour. */
@Composable
fun PhBadge(text: String, tone: PhTone = PhTone.Silver, modifier: Modifier = Modifier) {
    val x = PrayerHelperTheme.extras
    val (bg, fg) = when (tone) {
        PhTone.Accent -> x.yellowTint to x.accentText
        PhTone.Gold -> x.yellow to MaterialTheme.colorScheme.onPrimary
        PhTone.Silver -> x.sand to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(modifier.clip(CircleShape).background(bg).padding(horizontal = 12.dp, vertical = 4.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

/**
 * A choice between a few options with a white thumb that slides to the selection. One accessibility
 * group: each segment is a radio button with its own label. [tags] optionally names each segment for tests.
 */
@Composable
fun PhSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tags: List<String> = emptyList(),
) {
    val reduced = LocalReducedMotion.current
    val x = PrayerHelperTheme.extras
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(CircleShape).background(x.sand).padding(4.dp),
    ) {
        val segment = maxWidth / options.size
        val thumbOffset by animateDpAsState(
            targetValue = segment * selectedIndex.coerceIn(0, options.lastIndex),
            animationSpec = phTween(PhMotion.Standard, reduced = reduced),
            label = "thumb",
        )
        Box(
            Modifier.offset(x = thumbOffset).width(segment).height(44.dp)
                .clip(CircleShape).background(MaterialTheme.colorScheme.surface),
        )
        Row(Modifier.selectableGroup()) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val color by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    phTween(PhMotion.Quick, reduced = reduced),
                    label = "segment",
                )
                Box(
                    Modifier.width(segment).height(44.dp)
                        .selectable(selected = selected, onClick = { onSelect(index) }, role = Role.RadioButton)
                        .then(tags.getOrNull(index)?.let { Modifier.testTag(it) } ?: Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = color, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

/**
 * A circular progress ring that sweeps smoothly to its value, with [content] in the middle.
 * It is decoration for a value the screen also states in words ([description] is read by TalkBack).
 */
@Composable
fun PhProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    stroke: Dp = 10.dp,
    description: String = "",
    content: @Composable () -> Unit = {},
) {
    val reduced = LocalReducedMotion.current
    val animated by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        phTween(PhMotion.Slow, reduced = reduced),
        label = "ring",
    )
    val track = PrayerHelperTheme.extras.track
    val color = MaterialTheme.colorScheme.primary
    val width = with(LocalDensity.current) { stroke.toPx() }
    Box(
        modifier.size(size).semantics { if (description.isNotEmpty()) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val inset = width / 2
            val arc = Size(this.size.width - width, this.size.height - width)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(width, cap = StrokeCap.Round))
            if (animated > 0f) drawArc(color, -90f, 360f * animated, false, Offset(inset, inset), arc, style = Stroke(width, cap = StrokeCap.Round))
        }
        content()
    }
}

/** While something loads: a soft silver card that gently breathes (still when reduced motion is on). */
@Composable
fun PhSkeleton(modifier: Modifier = Modifier, height: Dp = 96.dp) {
    val reduced = LocalReducedMotion.current
    val alpha = if (reduced) 1f else {
        val t = rememberInfiniteTransition(label = "skeleton")
        val a by t.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1100, easing = PhMotion.Settle), RepeatMode.Reverse), label = "alpha")
        a
    }
    Box(
        modifier.fillMaxWidth().height(height).graphicsLayer { this.alpha = alpha }
            .clip(MaterialTheme.shapes.large).background(PrayerHelperTheme.extras.sand),
    )
}

/** An empty list says what belongs here and invites the next step. */
@Composable
fun PhEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    footer: String? = null,
) {
    PhCard(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(PrayerHelperTheme.extras.yellowTint),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = PrayerHelperTheme.extras.accentText, modifier = Modifier.size(32.dp)) }
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (footer != null) Text(footer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** A round icon-style button for steppers (plus and minus): 48dp, silver, settles when pressed. */
@Composable
fun PhRoundButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.size(48.dp).phPress(source, 0.92f).semantics { this.contentDescription = contentDescription },
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        border = BorderStroke(1.dp, PrayerHelperTheme.extras.track),
        interactionSource = source,
    ) { content() }
}

/**
 * Content settles in: it fades up from a few dp below, one item after another ([index] sets the order).
 * Plays once when the item first appears. With reduced motion it is simply there.
 */
fun Modifier.phReveal(index: Int = 0): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val progress = remember { androidx.compose.animation.core.Animatable(if (reduced) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!reduced) progress.animateTo(1f, tween(PhMotion.Emphasis, delayMillis = (index * 55).coerceAtMost(330), easing = PhMotion.Settle))
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 14.dp.toPx()
    }
}
