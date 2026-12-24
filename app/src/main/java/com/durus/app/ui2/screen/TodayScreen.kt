package com.durus.app.ui2.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.nav.LocalShell
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.Tab

@Composable
fun TodayScreen() {
    val shell = LocalShell.current
    ScreenFrame(stringResource(R.string.ui2_today), tab = Tab.TODAY, trailing = {
        InkIconButton(DurusIcons.Settings, stringResource(R.string.ui2_settings), { shell.open(Route.Settings) })
    }) {
        stillEmpty()
    }
}
