package com.ontariofishingmap.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ontariofishingmap.app.BuildConfig
import com.ontariofishingmap.app.R

@Composable
fun AboutDialog(
    totalSpotCount: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val contactEmail = stringResource(R.string.about_contact_email)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Explore $totalSpotCount Ontario lakes and rivers with offline 2026 sport fish consumption advisories from the Ontario Ministry of the Environment, Conservation and Parks.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Comments or suggestions?\n$contactEmail",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:$contactEmail")
                        putExtra(Intent.EXTRA_SUBJECT, "Ontario Fishing Map Feedback")
                    }
                    runCatching { context.startActivity(intent) }
                }
            ) {
                Text("Email Developer")
            }
        }
    )
}
