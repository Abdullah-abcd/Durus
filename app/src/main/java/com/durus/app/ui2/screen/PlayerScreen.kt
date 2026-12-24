package com.durus.app.ui2.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.component.InkIconButton
import com.durus.app.ui2.component.MiniUi
import com.durus.app.ui2.component.VideoThumb
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type
import com.durus.app.ui2.nav.LocalShell

/** The layer over the tabs, not a [com.durus.app.ui2.nav.Route]. Still without its video. [playing]: what the player holds. */
@Composable
fun PlayerScreen(playing: MiniUi?) {
    val shell = LocalShell.current
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = Space.screen)) {
        InkIconButton(DurusIcons.Down, stringResource(R.string.ui2_player_small), { shell.closePlayer() })
        if (playing != null) {
            VideoThumb(playing.video, Modifier.fillMaxWidth(), big = true)
            Text(playing.video.title, Modifier.padding(top = Space.m), style = Type.title)
        }
        EmptyState(DurusIcons.Play, stringResource(R.string.ui2_soon))
    }
}
