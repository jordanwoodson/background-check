package dev.bgcheck.app.ui.network

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.bgcheck.app.ui.Disclosure
import dev.bgcheck.app.ui.Muted
import dev.bgcheck.app.ui.Orange
import dev.bgcheck.network.domain.model.InternetRecommendation
import dev.bgcheck.network.domain.model.InternetRecommendations
import dev.bgcheck.network.domain.model.NetworkPackage

@Composable
internal fun InternetAdviceCard(recommendation: InternetRecommendation) {
    val uriHandler = LocalUriHandler.current
    Disclosure("Internet advice", "${recommendation.advice.label}. ${recommendation.reason}", modifier = Modifier.testTag("internet-advice")) {
        Text(recommendation.consequence, style = MaterialTheme.typography.bodyMedium)
        recommendation.notes.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
        recommendation.afterInstall?.let {
            Text("If reinstalled: ${it.advice.label}. ${it.reason} ${it.consequence}", style = MaterialTheme.typography.bodySmall)
        }
        Text(InternetRecommendations.GUIDANCE_NOTE, style = MaterialTheme.typography.bodySmall, color = Orange)
        recommendation.sourceUrl?.let { source ->
            TextButton(onClick = { runCatching { uriHandler.openUri(source) } }) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Source")
            }
        }
    }
}

@Composable
internal fun rememberInternetRecommendation(pkg: NetworkPackage): InternetRecommendation {
    val context = LocalContext.current
    val sharedUid = remember(pkg.uid) {
        pkg.uid >= 0 && (runCatching { context.packageManager.getPackagesForUid(pkg.uid)?.size }.getOrNull() ?: 0) > 1
    }
    return remember(pkg, sharedUid) { pkg.internetRecommendation(sharedUid) }
}
