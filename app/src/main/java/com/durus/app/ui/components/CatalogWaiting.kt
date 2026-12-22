package com.durus.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * For a page that has nothing saved yet: loads the catalog by itself, again when the network comes
 * back. Without network (or if loading failed): a short message and "Retry", never an endless wheel.
 */
@Composable
fun CatalogWaiting(modifier: Modifier) {
    val online by NetworkState.online.collectAsStateWithLifecycle()
    var attempt by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(online, attempt) {
        loading = true
        // A network that just came back may need a few seconds before it answers: try 3 times.
        for (i in 1..3) {
            // Apart from the page: leaving the tab does not cut the loading.
            AppGraph.io.launch { runCatching { AppGraph.catalog.refresh() } }.join()
            if (!online || AppGraph.catalog.rows.value.isNotEmpty()) break
            delay(2_000)
        }
        loading = false
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (loading && online) CircularProgressIndicator(color = com.durus.app.ui.theme.Accent)
        else CenteredMessage(stringResource(R.string.error_loading), stringResource(R.string.retry)) { attempt++ }
    }
}
