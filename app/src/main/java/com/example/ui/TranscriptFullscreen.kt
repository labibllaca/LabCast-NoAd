package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.TranscriptSegment
import com.example.player.ScanProgress
import com.example.ui.theme.AdGold
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.DarkCharcoal
import com.example.ui.theme.LightCard
import com.example.ui.theme.LightPrimary
import com.example.ui.theme.LocalCustomColors
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.delay
import java.util.Locale

internal data class SelectableTextRow(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

internal fun selectableTextRows(
    scanProgress: ScanProgress?,
    transcriptSegments: List<TranscriptSegment>,
    durationMs: Long
): List<SelectableTextRow> {
    val sentences = scanProgress?.sentences.orEmpty()
    if (sentences.isNotEmpty()) {
        return sentences.map { SelectableTextRow(it.startMs, it.endMs, it.text) }
    }
    return transcriptSegments.mapIndexed { index, segment ->
        val startMs = segment.startTimeSeconds * 1_000L
        val nextStartMs = transcriptSegments.getOrNull(index + 1)?.startTimeSeconds?.times(1_000L)
        val endMs = nextStartMs ?: durationMs.takeIf { it > startMs } ?: (startMs + 30_000L)
        SelectableTextRow(startMs, endMs.coerceAtLeast(startMs + 1_000L), segment.text)
    }
}

internal fun selectableTextSourceLabel(
    scanProgress: ScanProgress?,
    transcriptSegments: List<TranscriptSegment>
): String = when {
    !scanProgress?.sentences.isNullOrEmpty() -> "Gezielte Ad-Fenster"
    transcriptSegments.isNotEmpty() -> "Skript"
    else -> ""
}

@Composable
fun ScanTextFullscreenDialog(
    episodeId: String,
    episodeTitle: String,
    durationMs: Long,
    scanProgress: ScanProgress?,
    transcriptSegments: List<TranscriptSegment>,
    manualRangeCount: Int,
    statusMessage: String?,
    onClearStatus: () -> Unit,
    onMarkAd: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalCustomColors.current
    val primaryAccent = if (colors.isDark) CyberGreen else LightPrimary
    val adAccent = if (colors.isDark) AdGold else androidx.compose.ui.graphics.Color(0xFFD97706)

    var startMs by remember(episodeId) { mutableStateOf<Long?>(null) }
    var endMs by remember(episodeId) { mutableStateOf<Long?>(null) }

    val rows = remember(scanProgress, transcriptSegments, durationMs) {
        selectableTextRows(scanProgress, transcriptSegments, durationMs)
    }
    val sourceLabel = selectableTextSourceLabel(scanProgress, transcriptSegments)

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2_500L)
            onClearStatus()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("scan_text_fullscreen"),
            color = colors.cardBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Subtitles,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.width(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ad-Fenster-Text",
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = episodeTitle,
                            color = colors.textMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("scan_text_close")
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = sourceLabel,
                        color = adAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$manualRangeCount manuelle Ads markiert",
                        color = colors.textMuted,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (rows.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            Text(
                                text = scanProgress?.text?.ifBlank { "Kein Text aus den ausgewählten Werbefenstern verfügbar." }
                                    ?: "Kein Text aus den ausgewählten Werbefenstern verfügbar.",
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                lineHeight = 21.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(rows) { index, row ->
                            val selectionStart = startMs
                            val selectionEnd = endMs
                            val isStart = selectionStart == row.startMs
                            val isSelected = selectionStart != null && selectionEnd != null &&
                                row.startMs >= selectionStart && row.endMs <= selectionEnd
                            val borderColor = when {
                                isStart -> primaryAccent
                                isSelected -> primaryAccent.copy(alpha = 0.6f)
                                else -> colors.itemBorder
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            isStart -> primaryAccent.copy(alpha = 0.18f)
                                            isSelected -> primaryAccent.copy(alpha = 0.10f)
                                            else -> if (colors.isDark) DarkCharcoal else LightCard
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .border(
                                        width = if (isStart || isSelected) 2.dp else 1.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        val currentStart = startMs
                                        when {
                                            currentStart == null -> {
                                                startMs = row.startMs
                                                endMs = null
                                            }
                                            row.startMs < currentStart -> {
                                                startMs = row.startMs
                                                endMs = null
                                            }
                                            row.startMs == currentStart -> {
                                                startMs = null
                                                endMs = null
                                            }
                                            else -> endMs = row.endMs
                                        }
                                    }
                                    .padding(12.dp)
                                    .testTag("scan_text_row_$index")
                            ) {
                                Text(
                                    text = formatTimestamp(row.startMs),
                                    color = if (isStart || isSelected) primaryAccent else colors.textMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = row.text,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }

                if (statusMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        color = adAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("scan_text_status")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val selectionLabel = if (startMs != null && endMs != null) {
                        "${formatTimestamp(startMs!!)} – ${formatTimestamp(endMs!!)}"
                    } else {
                        "Sätze antippen: Start, dann Ende"
                    }
                    Text(
                        text = selectionLabel,
                        color = colors.textMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            startMs = null
                            endMs = null
                        },
                        enabled = startMs != null,
                        modifier = Modifier.testTag("scan_text_clear_selection")
                    ) {
                        Text("Auswahl löschen", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            val start = startMs
                            val end = endMs
                            if (start != null && end != null && end > start) {
                                onMarkAd(start, end)
                                startMs = null
                                endMs = null
                            }
                        },
                        enabled = startMs != null && endMs != null && endMs!! > startMs!!,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AdGold,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("scan_text_mark_button")
                    ) {
                        Text("Als Ad markieren", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}
