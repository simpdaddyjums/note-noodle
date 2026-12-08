package com.notenoodle.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.notenoodle.app.ui.theme.Brand
import com.notenoodle.app.ui.theme.Type
import com.notenoodle.app.ui.theme.colors

val Pill = RoundedCornerShape(999.dp)

/** A white (or dark-surface) rounded card. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    radius: Dp = 24.dp,
    background: Color = colors.surface,
    gap: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(radius)).background(background).padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
fun SectionHeading(text: String) {
    Text(text, style = Type.label(), color = colors.muted, modifier = Modifier.padding(start = 8.dp))
}

/** Round colored button holding an icon, used for back / close. */
@Composable
fun RoundIconButton(
    background: Color,
    contentDescription: String,
    size: Dp = 48.dp,
    onClick: () -> Unit,
    tapSound: Boolean = true,
    icon: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier.size(size).juicy(background.takeIf { it != colors.surface && it != colors.track }, squish = 0.88f, sound = tapSound).clip(CircleShape).background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalGlyph provides glyphOn(background)) { icon() }
    }
}

/** The bright palette colour a glyph wears on a palette background: grape on the warm yellows, white elsewhere. */
fun glyphOn(bg: Color): Color = when (bg) {
    Brand.Sunshine, Brand.Pink, Brand.TealLight, Brand.GrapeLight, Brand.RaspberryLight -> Brand.Grape
    Brand.Grape, Brand.Teal, Brand.Raspberry -> Brand.Sunshine
    else -> Brand.White
}

/** The glyph colour the enclosing round button or disc picked for its background. */
val LocalGlyph = androidx.compose.runtime.staticCompositionLocalOf { Brand.Grape }

/** A small white shine in a bubble's upper left. Use sparingly, only where something should draw the eye, and never over a symbol. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.bubbleShine(c: Offset = Offset(size.width / 2f, size.height / 2f), r: Float = size.minDimension / 2f) {
    drawCircle(Brand.White.copy(alpha = 0.85f), r * 0.16f, Offset(c.x - r * 0.46f, c.y - r * 0.46f))
    drawCircle(Brand.White.copy(alpha = 0.85f), r * 0.08f, Offset(c.x - r * 0.18f, c.y - r * 0.66f))
}

@Composable
fun BackIcon(color: Color = LocalGlyph.current, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val p = Path().apply { moveTo(s * 0.62f, s * 0.25f); lineTo(s * 0.38f, s * 0.5f); lineTo(s * 0.62f, s * 0.75f) }
        drawPath(p, color, style = Stroke(width = s * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ForwardIcon(color: Color, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val p = Path().apply { moveTo(s * 0.38f, s * 0.25f); lineTo(s * 0.62f, s * 0.5f); lineTo(s * 0.38f, s * 0.75f) }
        drawPath(p, color, style = Stroke(width = s * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun CloseIcon(color: Color = LocalGlyph.current, size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val w = s * 0.12f
        drawLine(color, Offset(s * 0.25f, s * 0.25f), Offset(s * 0.75f, s * 0.75f), w, StrokeCap.Round)
        drawLine(color, Offset(s * 0.75f, s * 0.25f), Offset(s * 0.25f, s * 0.75f), w, StrokeCap.Round)
    }
}

@Composable
fun CheckIcon(color: Color, size: Dp = 18.dp, stroke: Float = 0.13f) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val p = Path().apply { moveTo(s * 0.2f, s * 0.52f); lineTo(s * 0.4f, s * 0.72f); lineTo(s * 0.8f, s * 0.3f) }
        drawPath(p, color, style = Stroke(width = s * stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PlayIcon(color: Color, size: Dp = 26.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val p = Path().apply { moveTo(s * 0.33f, s * 0.2f); lineTo(s * 0.85f, s * 0.5f); lineTo(s * 0.33f, s * 0.8f); close() }
        drawPath(p, color)
    }
}

@Composable
fun RestartIcon(color: Color, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val w = s * 0.1f
        drawArc(color, startAngle = -150f, sweepAngle = 300f, useCenter = false, topLeft = Offset(s * 0.17f, s * 0.17f), size = Size(s * 0.66f, s * 0.66f), style = Stroke(w, cap = StrokeCap.Round))
        val p = Path().apply { moveTo(s * 0.17f, s * 0.15f); lineTo(s * 0.17f, s * 0.36f); lineTo(s * 0.38f, s * 0.36f) }
        drawPath(p, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun LockIcon(color: Color, size: Dp = 16.dp, open: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val w = s * 0.1f
        drawRoundRect(color, topLeft = Offset(s * 0.2f, s * 0.46f), size = Size(s * 0.6f, s * 0.42f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.12f), style = Stroke(w))
        val p = Path().apply {
            moveTo(s * 0.33f, s * 0.46f); lineTo(s * 0.33f, s * 0.33f)
            arcTo(androidx.compose.ui.geometry.Rect(s * 0.33f, s * 0.14f, s * 0.67f, s * 0.48f), 180f, if (open) 150f else 180f, false)
        }
        drawPath(p, color, style = Stroke(w, cap = StrokeCap.Round))
    }
}

@Composable
fun BookIcon(color: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val w = s * 0.09f
        val p = Path().apply {
            moveTo(s * 0.12f, s * 0.23f)
            cubicTo(s * 0.24f, s * 0.18f, s * 0.37f, s * 0.18f, s * 0.5f, s * 0.26f)
            cubicTo(s * 0.63f, s * 0.18f, s * 0.76f, s * 0.18f, s * 0.88f, s * 0.23f)
            lineTo(s * 0.88f, s * 0.79f)
            cubicTo(s * 0.76f, s * 0.74f, s * 0.63f, s * 0.74f, s * 0.5f, s * 0.82f)
            cubicTo(s * 0.37f, s * 0.74f, s * 0.24f, s * 0.74f, s * 0.12f, s * 0.79f)
            close()
        }
        drawPath(p, color, style = Stroke(w, join = StrokeJoin.Round))
        drawLine(color, Offset(s * 0.5f, s * 0.26f), Offset(s * 0.5f, s * 0.82f), w, StrokeCap.Round)
    }
}

@Composable
fun RotateIcon(color: Color, landscape: Boolean, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val w = s * 0.09f
        val rect = if (landscape) androidx.compose.ui.geometry.Rect(s * 0.1f, s * 0.42f, s * 0.6f, s * 0.9f) else androidx.compose.ui.geometry.Rect(s * 0.12f, s * 0.38f, s * 0.62f, s * 0.88f)
        drawRoundRect(color, rect.topLeft, rect.size, androidx.compose.ui.geometry.CornerRadius(s * 0.1f), style = Stroke(w))
        drawArc(color, -90f, 90f, false, Offset(s * 0.3f, s * 0.14f), Size(s * 0.56f, s * 0.56f), style = Stroke(w, cap = StrokeCap.Round))
        val p = Path().apply { moveTo(s * 0.72f, s * 0.38f); lineTo(s * 0.86f, s * 0.42f); lineTo(s * 0.9f, s * 0.28f) }
        drawPath(p, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** A small card with three lines: the cheat sheet. */
@Composable
fun SheetIcon(color: Color, size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width
        val w = s * 0.1f
        drawRoundRect(color, Offset(s * 0.16f, s * 0.12f), Size(s * 0.68f, s * 0.76f), CornerRadius(s * 0.12f), style = Stroke(w))
        listOf(0.36f, 0.52f, 0.68f).forEachIndexed { i, y ->
            drawLine(color, Offset(s * 0.32f, s * y), Offset(s * (if (i == 2) 0.56f else 0.68f), s * y), w, StrokeCap.Round)
        }
    }
}

/** Two overlapping palette bubbles, coral and sky with a grape lens: the "listen to them together" glyph. */
@Composable
fun TogetherIcon(@Suppress("UNUSED_PARAMETER") color: Color = Brand.Grape, size: Dp = 32.dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.width; val r = s * 0.27f
        val l = Offset(s * 0.33f, s * 0.5f); val rt = Offset(s * 0.67f, s * 0.5f)
        drawLensCircle(rt, r, Brand.Sky, inside = l to r, insideFill = Brand.Grape)
        drawCircle(Brand.Coral, r, l)
        val clip = Path().apply { addOval(androidx.compose.ui.geometry.Rect(l.x - r, l.y - r, l.x + r, l.y + r)) }
        clipPath(clip) { drawCircle(Brand.Grape, r, rt) }
    }
}

/** The grape primary pill button. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, height: Dp = 48.dp, enabled: Boolean = true, onClick: () -> Unit) {
    PillButton(text, modifier, height, background = colors.grape, foreground = Brand.White, enabled = enabled, onClick = onClick)
}

/** A flat pill button on the surface or track color. */
@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    background: Color = colors.surface,
    foreground: Color = colors.ink,
    enabled: Boolean = true,
    textStyle: TextStyle = Type.strong(),
    leading: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = 16.dp,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier.height(height).juicy(background.takeIf { it != colors.surface && it != colors.track }).clip(Pill).background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) leading()
        Text(text, style = textStyle, color = foreground, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** The pill switch from the design (56×32, white knob). */
@Composable
fun PillSwitch(checked: Boolean, onToggle: () -> Unit, label: String) {
    val c = colors
    Box(
        modifier = Modifier.width(56.dp).height(32.dp).juicy(c.grape, squish = 0.9f).clip(Pill)
            .background(if (checked) c.grape else c.switchOff)
            .clickable(role = Role.Switch, onClick = onToggle)
            .semantics { contentDescription = label }
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(Brand.White))
    }
}

/** Segmented control: a track with one pressed grape pill. */
@Composable
fun <T> Segmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    background: Color = colors.track,
    height: Dp = 40.dp,
    fill: Boolean = true,
    textSize: Int = 14,
) {
    val c = colors
    Row(
        modifier = modifier.clip(Pill).background(background).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { o ->
            val on = o == selected
            Box(
                modifier = (if (fill) Modifier.weight(1f) else Modifier)
                    .height(height).juicy(c.grape, squish = 0.92f).clip(Pill)
                    .background(if (on) c.grape else Color.Transparent)
                    .clickable(enabled = enabled, role = Role.RadioButton) { onPick(o) }
                    .padding(horizontal = if (fill) 8.dp else 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(o), style = Type.label(size = textSize), color = if (on) Brand.White else c.ink, maxLines = 1)
            }
        }
    }
}

/** A switch row with a title and optional helper text. */
@Composable
fun SwitchRow(title: String, checked: Boolean, onToggle: () -> Unit, helper: String? = null) {
    Row(Modifier.fillMaxWidth().then(if (helper == null) Modifier.height(48.dp) else Modifier), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.strong())
            if (helper != null) Text(helper, style = Type.caption(), color = colors.muted)
        }
        PillSwitch(checked, onToggle, title)
    }
}

@Composable
fun ProgressBar(fraction: Float, height: Dp = 10.dp, color: Color = Brand.Sunshine, track: Color = colors.track, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(height).clip(Pill).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).clip(Pill).background(color))
    }
}

@Composable
fun Tag(text: String, background: Color, foreground: Color = Brand.InkOnColor, height: Dp = 28.dp) {
    Box(Modifier.height(height).clip(Pill).background(background).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, style = Type.bold(size = 12, line = 16), color = foreground)
    }
}

@Composable
fun DashedPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.height(48.dp).border(2.dp, colors.line, Pill).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = Type.label(), maxLines = 1) }
}


/**
 * A back button that fades in at the top-left once the screen's own header has scrolled away,
 * so there is always a way back without scrolling up first.
 */
@Composable
fun BoxScope.PinnedBack(scroll: ScrollState, background: Color, description: String = "Back", title: String? = null, onClick: () -> Unit) {
    val c = colors
    val show = scroll.value > 140
    val a by animateFloatAsState(if (show) 1f else 0f, label = "pinnedBack")
    if (a > 0.01f) {
        Row(
            Modifier.align(Alignment.TopStart).padding(start = 20.dp, top = 24.dp, end = 20.dp)
                .graphicsLayer { alpha = a; translationY = -(1f - a) * 24.dp.toPx() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(background, description, onClick = onClick) { BackIcon() }
            if (title != null) {
                Box(Modifier.height(48.dp).shadow(6.dp, Pill).clip(Pill).background(c.canvas).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text(title, style = Type.heading(20, 26), color = c.head, maxLines = 1)
                }
            }
        }
    }
}
