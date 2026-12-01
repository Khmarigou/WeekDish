package com.khmarigou.weekdish.feature.donation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.donation.DonationLink

/**
 * Whether donations can be offered: the real Ko-fi link is set, or this is a debug build where the
 * provisional link is shown to preview the design.
 */
@Composable
fun donationsAvailable(): Boolean =
    DonationLink.isConfigured() || booleanResource(R.bool.preview_donation_placeholder)

/** "Faire un don" button opening the Ko-fi page in the browser, outside the app. */
@Composable
fun DonateButton(modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val uriHandler = LocalUriHandler.current
    Button(
        onClick = {
            onClick()
            uriHandler.openUri(DonationLink.URL)
        },
        shape = CircleShape,
        modifier = modifier
    ) {
        Icon(imageVector = Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.support_button))
    }
}

/** Rare reminder: shown by [DonationReminderViewModel] at most every few months. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonationReminderSheet(
    onDonate: () -> Unit,
    onLater: () -> Unit,
    onNeverAgain: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onLater) {
        DonationReminderContent(onDonate = onDonate, onLater = onLater, onNeverAgain = onNeverAgain)
    }
}

@Composable
fun DonationReminderContent(
    onDonate: () -> Unit,
    onLater: () -> Unit,
    onNeverAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = stringResource(R.string.donation_reminder_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = stringResource(R.string.donation_reminder_text),
            style = MaterialTheme.typography.bodyLarge
        )
        DonateButton(onClick = onDonate, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onNeverAgain) { Text(stringResource(R.string.donation_reminder_never)) }
            TextButton(onClick = onLater) { Text(stringResource(R.string.donation_reminder_later)) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DonationReminderPreview() {
    WeekDishTheme {
        DonationReminderContent(onDonate = {}, onLater = {}, onNeverAgain = {})
    }
}
