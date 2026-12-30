package com.mebudget.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.util.AppLinks

/**
 * In-app Privacy Policy, open-source transparency, and feedback screen.
 * Readable 100% offline; external links only open via Android intents when tapped.
 */
@Composable
fun PrivacyAboutScreen(
    onBackClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { onShowMessage("No browser app found to open link.") }
    }

    fun openSuggestionsEmail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(AppLinks.SUGGESTIONS_MAILTO))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure {
                onShowMessage("No email app found. Reach us at ${AppLinks.SUGGESTIONS_EMAIL}")
            }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = MeBudgetIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = stringResource(R.string.privacy_about_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 48.dp)
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "links_card") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LinkActionRow(
                            icon = MeBudgetIcons.Globe,
                            title = stringResource(R.string.privacy_github_title),
                            subtitle = stringResource(R.string.privacy_github_subtitle),
                            onClick = { openUrl(AppLinks.GITHUB_REPO_URL) }
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        LinkActionRow(
                            icon = MeBudgetIcons.Shield,
                            title = stringResource(R.string.privacy_web_title),
                            subtitle = stringResource(R.string.privacy_web_subtitle),
                            onClick = { openUrl(AppLinks.PRIVACY_POLICY_WEB_URL) }
                        )
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        LinkActionRow(
                            icon = MeBudgetIcons.Mail,
                            title = stringResource(R.string.privacy_suggestions_title),
                            subtitle = stringResource(R.string.privacy_suggestions_subtitle),
                            onClick = { openSuggestionsEmail() }
                        )
                    }
                }
            }

            item(key = "policy_summary") {
                PolicySection(
                    title = "100% offline privacy guarantee",
                    body = "meBudget collects, transmits, sells, or shares zero personal or financial data. " +
                        "The android.permission.INTERNET permission is strictly omitted from the app manifest, " +
                        "so the app cannot make network requests of any kind."
                )
            }

            item(key = "policy_storage") {
                PolicySection(
                    title = "Where your data lives",
                    body = "Expenses, allowances, loans, category templates, keywords, monthly caps, " +
                        "exchange rates, the last 10 deleted entries (for local Undo), and preferences are stored " +
                        "exclusively on your device in local SQLite (Room) and DataStore."
                )
            }

            item(key = "policy_permissions") {
                PolicySection(
                    title = "Permissions & features",
                    body = "• RECORD_AUDIO (optional): Used only when you tap the mic button for on-device speech recognition. Audio is never saved or sent to any server.\n" +
                        "• Biometric / Device Lock (optional): Uses Android's native BiometricPrompt. meBudget never sees your fingerprint or PIN.\n" +
                        "• CSV Export / Import (user-initiated): Uses Android's system file picker so the app only touches the file you choose."
                )
            }

            item(key = "policy_widget") {
                PolicySection(
                    title = "Quick Log home-screen widget",
                    body = "The optional 4×2 home-screen widget is write-only. It never displays balances, totals, " +
                        "categories, or history, and allows adding a new entry without unlocking App Lock."
                )
            }

            item(key = "policy_deletion") {
                PolicySection(
                    title = "Your control & deletion",
                    body = "Delete any entry by swiping left on Log or All expenses, remove categories or loans " +
                        "from Budget, or clear all data via Android Settings → Apps → meBudget → Clear storage " +
                        "or uninstalling the app."
                )
            }

            item(key = "policy_footer") {
                Text(
                    text = "Effective December 26, 2026 • Last updated December 30, 2026\n" +
                        "Contact: ${AppLinks.SUGGESTIONS_EMAIL}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun LinkActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = MeBudgetIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun PolicySection(
    title: String,
    body: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
