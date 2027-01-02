package net.kollnig.reddblockandroid.ui.screen

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.kollnig.reddblockandroid.R
import net.kollnig.reddblockandroid.service.OpeningCountdown

@Composable
internal fun OpeningPauseScreen(
    label: String,
    countdown: OpeningCountdown,
    appPackage: String?,
    onDecline: () -> Unit,
    onComplete: () -> Unit
) {
    BackHandler(onBack = onDecline)
    var remaining by remember { mutableStateOf(countdown.remaining(SystemClock.elapsedRealtime())) }
    LaunchedEffect(remaining) {
        val millis = remaining ?: return@LaunchedEffect
        if (millis == 0L) {
            onComplete()
        } else {
            delay(minOf(millis, 1000L))
            remaining = countdown.remaining(SystemClock.elapsedRealtime())
        }
    }
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
        ) {
            if (appPackage != null) AppIcon(appPackage, 80.dp)
            Text(stringResource(R.string.opening_question, label),
                style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Button(onClick = onDecline, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.opening_decline))
            }
            val millis = remaining
            if (millis == null) {
                TextButton(onClick = {
                    val now = SystemClock.elapsedRealtime()
                    countdown.start(now)
                    remaining = countdown.remaining(now)
                }) {
                    Text(stringResource(R.string.opening_continue, label))
                }
            } else {
                Text(stringResource(R.string.opening_countdown, (millis + 999) / 1000),
                    Modifier.padding(vertical = 14.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
