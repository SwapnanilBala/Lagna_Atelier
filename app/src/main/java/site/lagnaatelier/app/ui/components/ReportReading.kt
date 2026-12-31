package site.lagnaatelier.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import site.lagnaatelier.app.R
import site.lagnaatelier.app.data.ErrorText
import site.lagnaatelier.app.data.ReadingLanguage
import site.lagnaatelier.app.data.ReadingReports
import site.lagnaatelier.app.data.ReportReason
import site.lagnaatelier.app.data.ReportSurface
import site.lagnaatelier.app.ui.theme.CardWhite
import site.lagnaatelier.app.ui.theme.Ink
import site.lagnaatelier.app.ui.theme.Muted

/** Where reports go. Null (previews, tests) shows no link. */
val LocalReadingReports = staticCompositionLocalOf<ReadingReports?> { null }

/**
 * The quiet line under every reading a model wrote: that it was, and a way to
 * report it without leaving the app, which Google Play asks for. [reading]
 * is the text as shown, and is what the report carries.
 */
@Composable
fun ReportReading(surface: ReportSurface, reading: String, modifier: Modifier = Modifier) {
    val reports = LocalReadingReports.current ?: return
    if (reading.isBlank()) return
    var open by rememberSaveable { mutableStateOf(false) }
    var sent by rememberSaveable(reading) { mutableStateOf(false) }

    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.report_ai_written),
            style = MaterialTheme.typography.labelMedium,
            color = Muted,
            modifier = Modifier.weight(1f),
        )
        if (sent) {
            Text(
                stringResource(R.string.report_ai_sent),
                style = MaterialTheme.typography.labelMedium,
                color = Ink,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        } else {
            Box(
                Modifier.clip(CircleShape).clickable(role = Role.Button) { open = true }.heightIn(min = 40.dp).padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.report_ai_action), style = MaterialTheme.typography.labelMedium, color = Ink)
            }
        }
    }
    if (open) {
        ReportDialog(
            reports,
            surface,
            reading,
            onClose = { open = false },
            onSent = {
                open = false
                sent = true
            },
        )
    }
}

private val ReportReason.label: Int
    get() = when (this) {
        ReportReason.Offensive -> R.string.report_ai_offensive
        ReportReason.Harmful -> R.string.report_ai_harmful
        ReportReason.Wrong -> R.string.report_ai_wrong
        ReportReason.Other -> R.string.report_ai_other
    }

@Composable
private fun ReportDialog(
    reports: ReadingReports,
    surface: ReportSurface,
    reading: String,
    onClose: () -> Unit,
    onSent: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var reason by rememberSaveable { mutableStateOf<ReportReason?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    /* Not saved: a send in flight ends with the dialog that started it. */
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = { if (!sending) onClose() },
        containerColor = CardWhite,
        title = { Text(stringResource(R.string.report_ai_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.selectableGroup()) {
                    ReportReason.entries.forEach { choice ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(selected = reason == choice, enabled = !sending, role = Role.RadioButton) { reason = choice },
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = reason == choice,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = Ink, unselectedColor = Muted),
                            )
                            Text(stringResource(choice.label), style = MaterialTheme.typography.bodyMedium, color = Ink)
                        }
                    }
                }
                LiquidTextField(
                    value = note,
                    onValueChange = { note = it.take(ReadingReports.MAX_NOTE) },
                    label = stringResource(R.string.report_ai_note),
                )
                Text(stringResource(R.string.report_ai_privacy), style = MaterialTheme.typography.bodySmall, color = Muted)
                error?.let {
                    Text(
                        stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            val chosen = reason
            TextButton(
                enabled = chosen != null && !sending,
                onClick = {
                    if (chosen == null) return@TextButton
                    sending = true
                    error = null
                    scope.launch {
                        try {
                            reports.send(surface, chosen, reading, note, ReadingLanguage.current)
                            onSent()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = ErrorText.of(e)
                        } finally {
                            sending = false
                        }
                    }
                },
            ) {
                Text(
                    stringResource(if (sending) R.string.report_ai_sending else R.string.report_ai_send),
                    color = if (chosen != null && !sending) Ink else Muted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !sending) { Text(stringResource(R.string.intake_cancel), color = Muted) }
        },
    )
}
