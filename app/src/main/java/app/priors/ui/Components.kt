package app.priors.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.priors.R
import app.priors.model.Finding

val CardShape = RoundedCornerShape(22.dp)
val SmallShape = RoundedCornerShape(14.dp)
val PillShape = RoundedCornerShape(50)

@Composable
fun Ico(@DrawableRes res: Int, tint: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Icon(painterResource(res), contentDescription = null, tint = tint, modifier = modifier.size(size))
}

@Composable
fun Eyebrow(text: String, color: Color = pal.muted, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = type.eyebrow, color = color, modifier = modifier)
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = pal.surface,
    onClick: (() -> Unit)? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = pal
    var m = modifier.fillMaxWidth().clip(CardShape).background(color)
    if (!p.dark) m = m.border(1.dp, p.line, CardShape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(padding), content = content)
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, color: Color = pal.accent, onColor: Color = pal.onAccent, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = 48.dp).clip(PillShape).background(color).clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = type.uiStrong, color = onColor, textAlign = TextAlign.Center)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    val p = pal
    Row(
        modifier.heightIn(min = 46.dp).clip(PillShape).border(1.dp, p.line, PillShape).clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Ico(icon, p.ink, 18.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = type.uiStrong, color = p.ink)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, color: Color = pal.accent, onClick: () -> Unit) {
    val p = pal
    val bg = if (selected) color else Color.Transparent
    val fg = if (selected) (if (p.dark) p.bg else Color.White) else p.ink
    Box(
        Modifier.clip(PillShape).background(bg).border(1.dp, if (selected) color else p.line, PillShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    ) { Text(text, style = type.ui, color = fg) }
}

@Composable
fun AreaTag(area: String, label: String, modifier: Modifier = Modifier) {
    val p = pal
    val c = areaColor(area, p.dark)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(7.dp))
        Text(label, style = type.tiny, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GradeTag(grade: String, modifier: Modifier = Modifier, long: Boolean = false) {
    val p = pal
    val c = gradeColor(grade)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        GradeBars(grade, c)
        Spacer(Modifier.width(8.dp))
        Text(if (long) gradeName(grade) + " evidence" else gradeName(grade), style = type.tiny, color = p.muted)
    }
}

@Composable
fun VerdictTag(verdict: String) {
    val p = pal
    val c = areaColor("revised", p.dark)
    Box(Modifier.clip(PillShape).background(c.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(verdict, style = type.tiny, color = c)
    }
}

@Composable
fun FindingRow(f: Finding, areaName: String, onClick: () -> Unit, trailing: String? = null) {
    val p = pal
    val t = type
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        CoverArt(f, Modifier.size(58.dp).clip(SmallShape), strokeDp = 1.4f)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(f.title, style = t.titleS, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(f.claim, style = t.uiS, color = p.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradeTag(f.grade)
                Spacer(Modifier.width(12.dp))
                AreaTag(f.area, f.verdict ?: areaName, Modifier.weight(1f, fill = false))
                if (trailing != null) {
                    Spacer(Modifier.weight(1f))
                    Text(trailing, style = t.tiny, color = p.faint)
                }
            }
        }
    }
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(pal.line))
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val p = pal
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Eyebrow(text, p.muted, Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, style = type.uiStrong, color = p.accent, modifier = Modifier.clip(PillShape).clickable(onClick = onAction).padding(horizontal = 8.dp, vertical = 4.dp))
        }
    }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    val p = pal
    Row(
        Modifier.fillMaxWidth().background(p.bg).windowInsetsPadding(WindowInsets.statusBars).height(56.dp).padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Ico(R.drawable.ic_back, p.ink)
        }
        Text(title, style = type.uiStrong, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 6.dp))
        actions()
    }
}

@Composable
fun IconAction(@DrawableRes res: Int, tint: Color = pal.ink, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Ico(res, tint)
    }
}

@Composable
fun Bar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val p = pal
    Box(modifier.fillMaxWidth().height(height).clip(PillShape).background(lerp(p.surface2, p.line, 0.5f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(PillShape).background(color))
    }
}

@Composable
fun LinkRow(title: String, detail: String? = null, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    val p = pal
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Ico(icon, p.muted, 21.dp)
            Spacer(Modifier.width(14.dp))
        }
        Text(title, style = type.ui, color = p.ink, modifier = Modifier.weight(1f))
        if (detail != null) Text(detail, style = type.uiS, color = p.faint)
        Spacer(Modifier.width(6.dp))
        Ico(R.drawable.ic_chevron, p.faint, 18.dp)
    }
}

/** Light inline markup for lesson text: **bold** and _italic_. */
fun inline(text: String, strong: Color? = null): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end < 0) { append(text.substring(i)); i = text.length } else {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = strong ?: Color.Unspecified)) { append(text.substring(i + 2, end)) }
                    i = end + 2
                }
            }
            text[i] == '_' && (i == 0 || text[i - 1] == ' ' || text[i - 1] == '(') -> {
                val end = text.indexOf('_', i + 1)
                if (end < 0) { append(text[i]); i += 1 } else {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }
                    i = end + 1
                }
            }
            else -> { append(text[i]); i += 1 }
        }
    }
}

@Composable
fun Para(text: String, modifier: Modifier = Modifier) {
    Text(inline(text), style = type.body, color = pal.ink, modifier = modifier.padding(horizontal = 20.dp, vertical = 7.dp))
}

@Composable
fun Callout(text: String, color: Color, modifier: Modifier = Modifier, title: String? = null) {
    val p = pal
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).height(IntrinsicSize.Min).clip(SmallShape).background(color.copy(alpha = if (p.dark) 0.12f else 0.08f))) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(color))
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            if (title != null) {
                Eyebrow(title, color)
                Spacer(Modifier.height(6.dp))
            }
            Text(inline(text), style = type.bodyS, color = p.ink)
        }
    }
}

@Composable
fun EmptyNote(text: String) {
    Text(text, style = type.bodyS, color = pal.muted, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp))
}
