package com.durus.app.ui2.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.Tab

@Composable
fun ThreadScreen() {
    ScreenFrame(stringResource(R.string.ui2_thread), tab = Tab.THREAD) {
        stillEmpty()
    }
}
