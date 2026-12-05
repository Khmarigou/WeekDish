package com.khmarigou.weekdish.feature.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.update.UpdateLauncher
import com.khmarigou.weekdish.domain.update.AvailableUpdate
import org.koin.compose.koinInject

/** Newer version announced at the top of the settings and in About. */
@Composable
fun UpdateCard(
    update: AvailableUpdate,
    onDownloadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Outlined.SystemUpdate, contentDescription = null)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.update_available_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = stringResource(R.string.update_available_text, update.version),
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = onDownloadClick,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.update_download))
            }
        }
    }
}

/** Starts the update with the launcher of the build's update source. */
@Composable
fun rememberUpdateStarter(launcher: UpdateLauncher = koinInject()): (AvailableUpdate) -> Unit {
    val activity = LocalActivity.current
    return remember(activity, launcher) { { update -> activity?.let { launcher.launch(it, update) } } }
}

@Preview(showBackground = true)
@Composable
private fun UpdateCardPreview() {
    WeekDishTheme {
        UpdateCard(
            update = AvailableUpdate(version = "1.3.0", releasePageUrl = ""),
            onDownloadClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
