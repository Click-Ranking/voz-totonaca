package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.TotonacGeometricDivider

@Composable
fun AboutScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.about_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = stringResource(R.string.about_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TotonacGeometricDivider(modifier = Modifier.padding(vertical = 2.dp))

            DisclosureCard(
                icon = Icons.Rounded.RecordVoiceOver,
                title = stringResource(R.string.about_q1_title),
                body = stringResource(R.string.about_q1_body),
                accentTint = MaterialTheme.colorScheme.primary,
                accentBg = MaterialTheme.colorScheme.primaryContainer,
            )

            DisclosureCard(
                icon = Icons.Rounded.CloudQueue,
                title = stringResource(R.string.about_q2_title),
                body = stringResource(R.string.about_q2_body),
                accentTint = MaterialTheme.colorScheme.secondary,
                accentBg = MaterialTheme.colorScheme.secondaryContainer,
            )

            DisclosureCard(
                icon = Icons.Rounded.Lock,
                title = stringResource(R.string.about_q3_title),
                body = stringResource(R.string.about_q3_body),
                accentTint = MaterialTheme.colorScheme.tertiary,
                accentBg = MaterialTheme.colorScheme.tertiaryContainer,
            )

            DisclosureCard(
                icon = Icons.Rounded.Android,
                title = stringResource(R.string.about_q4_title),
                body = stringResource(R.string.about_q4_body),
                accentTint = MaterialTheme.colorScheme.secondary,
                accentBg = MaterialTheme.colorScheme.secondaryContainer,
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DisclosureCard(
    icon: ImageVector,
    title: String,
    body: String,
    accentTint: androidx.compose.ui.graphics.Color,
    accentBg: androidx.compose.ui.graphics.Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = accentBg,
                    contentColor = accentTint,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
