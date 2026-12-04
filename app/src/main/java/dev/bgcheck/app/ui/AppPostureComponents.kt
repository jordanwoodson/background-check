package dev.bgcheck.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.bgcheck.app.data.*

internal fun postureToneColor(tone: PostureTone): Color = when (tone) {
    PostureTone.GOOD -> Green
    PostureTone.INFO -> Cyan
    PostureTone.WARN -> Orange
    PostureTone.BLOCKED -> Red
    PostureTone.MUTED -> Muted
}

@Composable
internal fun PosturePill(
    label: String,
    tone: PostureTone,
    modifier: Modifier = Modifier,
) {
    val color = postureToneColor(tone)
    val bg = when (tone) {
        PostureTone.GOOD -> Green.copy(alpha = 0.12f)
        PostureTone.BLOCKED -> Red.copy(alpha = 0.12f)
        PostureTone.WARN -> Orange.copy(alpha = 0.12f)
        PostureTone.INFO -> Cyan.copy(alpha = 0.10f)
        PostureTone.MUTED -> PanelRaised
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppPostureCard(posture: AppPosture, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("app-posture-card"),
        color = Panel,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Outline),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Eyebrow("app posture")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PosturePill("Activity: ${posture.activity.label}", posture.activity.tone)
                PosturePill("Network: ${posture.network.label}", posture.network.tone)
                PosturePill("Package: ${posture.pkg.label}", posture.pkg.tone)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(posture.activityDetail, style = MaterialTheme.typography.bodySmall, color = Muted)
                Text(posture.networkDetail, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

@Composable
internal fun AppVerdictCard(
    verdict: AppVerdict,
    modifier: Modifier = Modifier,
    details: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("app-verdict-card"),
        color = Panel,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Outline),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Eyebrow("what this app is & advice")
            SelectionContainer {
                Text(verdict.description, style = MaterialTheme.typography.bodyMedium, color = Foreground)
            }
            HorizontalDivider(color = Outline)
            VerdictLine("Removal", verdict.removalLabel, verdict.removalDetail, verdict.removalTone)
            VerdictLine("Internet", verdict.internetLabel, verdict.internetDetail, verdict.internetTone)
            Disclosure("Sources, notes & related apps", "Cana list, dependencies, citations and companions") {
                details()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerdictLine(label: String, value: String, detail: String, tone: PostureTone) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.align(Alignment.CenterVertically))
            PosturePill(value, tone)
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
internal fun ContainmentPresetsSection(
    plans: List<PresetPlan>,
    busy: Boolean,
    onSelectPreset: (PresetPlan) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.testTag("containment-presets"), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text("Quick containment", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text("Combine background, Doze and network settings in one confirmed step. Individual controls stay below.", style = MaterialTheme.typography.bodyMedium, color = Muted)
        plans.forEach { plan ->
            val current = plan.alreadyMatched
            val enabled = !busy && plan.available && !current
            Surface(
                onClick = { onSelectPreset(plan) },
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("preset-${plan.preset.name.lowercase()}")
                    .semantics { selected = current },
                color = if (current) PanelRaised else Panel,
                contentColor = if (enabled || current) Foreground else Muted,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, if (current) Green.copy(alpha = 0.6f) else Outline),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            plan.preset.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (current) Green else if (enabled) Foreground else Muted,
                        )
                        Text(plan.preset.summary, style = MaterialTheme.typography.bodySmall, color = Muted)
                        if (current) {
                            Text("Matches current settings", style = MaterialTheme.typography.labelMedium, color = Green)
                        } else if (plan.changes.isNotEmpty()) {
                            Text(plan.changes.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = Cyan)
                        } else if (plan.skippedNotes.isNotEmpty()) {
                            Text(plan.skippedNotes.first(), style = MaterialTheme.typography.labelSmall, color = Orange)
                        }
                    }
                    if (current) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Green, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = if (enabled) Purple else Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
