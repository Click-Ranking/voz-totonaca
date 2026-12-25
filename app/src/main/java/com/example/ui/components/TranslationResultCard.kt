package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConfidenceLevel
import com.example.model.PlaybackState
import com.example.model.SavedRecording
import java.util.Locale

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun ConfidenceBadge(
    confidence: ConfidenceLevel,
    modifier: Modifier = Modifier,
) {
    val (bgColor, fgColor) = when (confidence) {
        ConfidenceLevel.HIGH ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ConfidenceLevel.MEDIUM ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ConfidenceLevel.LOW, ConfidenceLevel.UNVERIFIABLE ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = modifier,
        color = bgColor,
        contentColor = fgColor,
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = if (confidence == ConfidenceLevel.HIGH) {
                    Icons.Rounded.Info
                } else {
                    Icons.Rounded.WarningAmber
                },
                contentDescription = stringResource(R.string.cd_warning_icon),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(R.string.label_confidence_prefix, confidence.labelEs),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
fun TranslationResultCard(
    recording: SavedRecording,
    playbackState: PlaybackState,
    onTogglePlay: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onRecordNew: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = recording.result
    val isThisPlaying = playbackState.playingRecordingId == recording.id && playbackState.isPlaying
    val progress = if (playbackState.playingRecordingId == recording.id) {
        playbackState.progress
    } else {
        0f
    }

    val sharePayload = buildString {
        if (result.totonacTranscription.isNotBlank()) {
            append("Totonaco (Amixtlán, aproximado): ")
            append(result.totonacTranscription)
            append("\n\n")
        }
        append("Español (traducción asistida por IA): ")
        append(result.spanishTranslation)
        if (result.linguisticNotes.isNotBlank()) {
            append("\n\nNotas: ")
            append(result.linguisticNotes)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Spanish translation primary card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("spanish_translation_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_spanish_translation),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { onCopy(result.spanishTranslation) },
                            modifier = Modifier.testTag("copy_spanish_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_text),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { onShare(sharePayload) },
                            modifier = Modifier.testTag("share_translation_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.cd_share_translation),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Text(
                    text = result.spanishTranslation.ifBlank {
                        stringResource(R.string.label_no_transcription)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                ConfidenceBadge(confidence = result.confidence)

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Audio playback strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("play_result_audio_button"),
                    ) {
                        Icon(
                            imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (isThisPlaying) R.string.cd_pause_audio else R.string.cd_play_audio,
                            ),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isThisPlaying) {
                                stringResource(R.string.action_pause)
                            } else {
                                stringResource(R.string.action_play)
                            },
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatDuration(recording.durationSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Totonac approximate transcription card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("totonac_transcription_card"),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.label_totonac_transcription),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (result.totonacTranscription.isNotBlank()) {
                        IconButton(
                            onClick = { onCopy(result.totonacTranscription) },
                            modifier = Modifier.testTag("copy_totonac_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_text),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Text(
                    text = result.totonacTranscription.ifBlank {
                        stringResource(R.string.label_no_transcription)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontStyle = if (result.totonacTranscription.isBlank()) {
                        FontStyle.Italic
                    } else {
                        FontStyle.Normal
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Honest linguistic notes card
        if (result.linguisticNotes.isNotBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_linguistic_notes),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = result.linguisticNotes,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        // Footer disclaimer
        Text(
            text = stringResource(R.string.label_disclaimer_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier
                    .weight(1f)
                    .testTag("retry_translation_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_retry),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_retry_translation))
            }
            FilledTonalButton(
                onClick = onRecordNew,
                modifier = Modifier
                    .weight(1f)
                    .testTag("record_new_button"),
            ) {
                Text(text = stringResource(R.string.action_record_new))
            }
        }
    }
}
