package com.durus.app.ui2.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.LocalLeaveUi2
import com.durus.app.ui2.component.PrimaryButton
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.part

@Composable
fun SettingsScreen() {
    val leave = LocalLeaveUi2.current
    ScreenFrame(stringResource(R.string.ui2_settings)) {
        stillEmpty()
        // Keep this one: updates still arrive in the old interface.
        part("leave") { PrimaryButton(stringResource(R.string.ui2_leave), leave, icon = DurusIcons.Leave) }
    }
}
