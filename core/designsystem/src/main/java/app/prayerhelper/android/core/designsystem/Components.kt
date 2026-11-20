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
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
 * The basic container: frosted glass (see [phGlass]) with 24dp corners, a luminous rim and a soft floating
 * shadow. [glass] picks how see-through it is; use [PhGlass.Scripture] for anything long to read. A [containerColor]
 * tints the glass (answered prayers use gold); [border] colours its edge. With [onClick] it is one tappable
 * control that settles slightly when pressed.
 */
@Composable
fun PhCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = Color.Unspecified,
    border: Color = Color.Unspecified,
    glass: PhGlass = PhGlass.Content,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val glassModifier = Modifier.phGlass(radius = 24.dp, level = glass, tint = containerColor, rim = border)
    if (onClick == null) {
        Surface(modifier.then(glassModifier), shape = shape, color = Color.Transparent) {
            Column(content = content)
        }
    } else {
        val source = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.phPress(source, 0.98f).then(glassModifier),
            shape = shape,
            color = Color.Transparent,
            interactionSource = source,
        ) { Column(content = content) }
    }
}

/** The main action: a glossy blue pill, at least 52dp tall. Disabled, it becomes quiet silver glass. */
@Composable
fun PhButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val glossy = if (enabled) Modifier.phGloss(source) else Modifier.phGlass(radius = null, level = PhGlass.Floating)
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp).phPress(source).then(glossy),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        interactionSource = source,
        content = content,
    )
}

/** A quieter action: a frosted glass pill with dark text. */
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
        modifier = modifier.heightIn(min = 52.dp).phPress(source).phGlass(radius = null, level = PhGlass.Floating),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        interactionSource = source,
        content = content,
    )
}

/** A text action in blue, at least 48dp tall. */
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
        interactionSource = source,
        content = content,
    )
}

/** Tone of a [PhBadge]. Gold is only for answered prayers and completed moments. */
enum class PhTone { Blue, Gold, Silver }

/** A small pill label ("Answered", "Completed", "Open"). Its words carry the meaning, not just its colour. */
@Composable
fun PhBadge(text: String, tone: PhTone = PhTone.Silver, modifier: Modifier = Modifier) {
    val x = PrayerHelperTheme.extras
    val (bg, fg) = when (tone) {
        PhTone.Blue -> x.blueTint to MaterialTheme.colorScheme.onPrimaryContainer
        PhTone.Gold -> x.goldTint to x.goldText
        PhTone.Silver -> x.silverSurface to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(modifier.clip(CircleShape).background(bg).border(1.dp, fg.copy(alpha = 0.14f), CircleShape).padding(horizontal = 12.dp, vertical = 4.dp)) {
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
    val haptic = LocalHapticFeedback.current
    val x = PrayerHelperTheme.extras
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(CircleShape).background(x.silverSurface.copy(alpha = 0.85f))
            .border(1.dp, x.hairline, CircleShape).padding(4.dp),
    ) {
        val segment = maxWidth / options.size
        val thumbOffset by animateDpAsState(
            targetValue = segment * selectedIndex.coerceIn(0, options.lastIndex),
            animationSpec = phTween(PhMotion.Standard, reduced = reduced),
            label = "thumb",
        )
        Box(
            Modifier.offset(x = thumbOffset).width(segment).height(44.dp)
                .phGlass(radius = null, level = PhGlass.Floating),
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
                        .selectable(selected = selected, onClick = { haptic.performHapticFeedback(HapticFeedbackType.SegmentTick); onSelect(index) }, role = Role.RadioButton)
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
 * A glass progress ring: a frosted track, a blue arc that sweeps smoothly with a soft glow and a bright
 * head, and (with [complete]) a gold finish. It decorates a value the screen also states in words
 * ([description] is read by TalkBack). Still when reduced motion is on.
 */
@Composable
fun PhProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    stroke: Dp = 12.dp,
    description: String = "",
    complete: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    val reduced = LocalReducedMotion.current
    val x = PrayerHelperTheme.extras
    val animated by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        phTween(PhMotion.Slow, reduced = reduced),
        label = "ring",
    )
    val finish by animateFloatAsState(if (complete) 1f else 0f, phTween(PhMotion.Slow, reduced = reduced), label = "ringGold")
    val track = x.silverSurface
    val rim = x.hairline
    val blue = MaterialTheme.colorScheme.primary
    val blueLight = lerp(blue, Color.White, 0.35f)
    val gold = x.gold
    val goldLight = lerp(x.gold, Color.White, 0.45f)
    val width = with(LocalDensity.current) { stroke.toPx() }
    Box(
        modifier.size(size).semantics { if (description.isNotEmpty()) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val inset = width * 0.9f
            val arc = Size(this.size.width - 2 * inset, this.size.height - 2 * inset)
            val tl = Offset(inset, inset)
            // The frosted track, with a pale edge so it reads as a groove of glass.
            drawArc(rim, 0f, 360f, false, tl, arc, style = Stroke(width + 2f, cap = StrokeCap.Round))
            drawArc(track, 0f, 360f, false, tl, arc, style = Stroke(width, cap = StrokeCap.Round))
            drawArc(Color.White.copy(alpha = 0.55f), 200f, 110f, false, Offset(tl.x + 1.5f, tl.y + 1.5f), Size(arc.width - 3f, arc.height - 3f), style = Stroke(2f, cap = StrokeCap.Round))
            if (animated > 0f) {
                val sweep = 360f * animated
                val c = lerp(blue, gold, finish)
                val cl = lerp(blueLight, goldLight, finish)
                // Glow, then the arc itself with a lit leading edge.
                drawArc(c.copy(alpha = 0.16f), -90f, sweep, false, Offset(tl.x - width * 0.5f, tl.y - width * 0.5f), Size(arc.width + width, arc.height + width), style = Stroke(width * 2f, cap = StrokeCap.Round))
                drawArc(c, -90f, sweep, false, tl, arc, style = Stroke(width, cap = StrokeCap.Round))
                drawArc(cl.copy(alpha = 0.55f), -90f, sweep, false, Offset(tl.x, tl.y - width * 0.18f), Size(arc.width, arc.height), style = Stroke(width * 0.28f, cap = StrokeCap.Round))
                val angle = Math.toRadians((-90f + sweep).toDouble())
                val r = arc.width / 2f
                val head = Offset(center.x + (r * Math.cos(angle)).toFloat(), center.y + (r * Math.sin(angle)).toFloat())
                drawCircle(Color.White.copy(alpha = 0.9f), width * 0.22f, head)
            }
        }
        content()
    }
}

/** While something loads: a frosted placeholder with a slow sheen passing over it (still when reduced motion is on). */
@Composable
fun PhSkeleton(modifier: Modifier = Modifier, height: Dp = 96.dp) {
    val reduced = LocalReducedMotion.current
    val sweep = if (reduced) 0.5f else {
        val t = rememberInfiniteTransition(label = "skeleton")
        val a by t.animateFloat(-0.3f, 1.3f, infiniteRepeatable(tween(1600, easing = PhMotion.Settle), RepeatMode.Restart), label = "sheen")
        a
    }
    Box(
        modifier.fillMaxWidth().height(height)
            .clip(MaterialTheme.shapes.large)
            .background(PrayerHelperTheme.extras.silverSurface)
            .drawBehind {
                if (!reduced) {
                    val w = size.width
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                            startX = w * (sweep - 0.25f), endX = w * (sweep + 0.25f),
                        ),
                    )
                }
            }
            .border(1.dp, PrayerHelperTheme.extras.hairline, MaterialTheme.shapes.large),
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
                Modifier.size(64.dp).phGlass(radius = null, level = PhGlass.Floating, tint = PrayerHelperTheme.extras.blueTint),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp)) }
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (footer != null) Text(footer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** A round floating glass button for steppers (plus and minus): 48dp, settles when pressed. */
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
        modifier = modifier.size(48.dp).phPress(source, 0.92f).phGlass(radius = null, level = PhGlass.Floating)
            .semantics { this.contentDescription = contentDescription },
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        border = null,
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Transparent),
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
