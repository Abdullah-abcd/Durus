package com.durus.app.ui2.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.durus.app.R
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Radius
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.design.Type

/** The field to search: the same in Explorer and in the Qur'an. */
@Composable
fun SearchBox(text: String, hint: String, onText: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Durus.colors; val focus = LocalFocusManager.current; val keyboard = LocalSoftwareKeyboardController.current
    Row(modifier.clip(Radius.tile).background(c.surface).heightIn(min = 52.dp).padding(start = Space.l), verticalAlignment = Alignment.CenterVertically) {
        Icon(DurusIcons.Search, null, Modifier.size(24.dp), tint = c.text2)
        BasicTextField(
            text, onText, Modifier.weight(1f).heightIn(min = 52.dp).semantics { contentDescription = hint },
            textStyle = Type.body.copy(color = c.text), cursorBrush = SolidColor(c.amber), singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); keyboard?.hide() }),
            decorationBox = { field ->
                // The margins are inside: the whole height is touched.
                Box(Modifier.heightIn(min = 52.dp).padding(horizontal = Space.m, vertical = Space.s), contentAlignment = Alignment.CenterStart) {
                    if (text.isEmpty()) Text(hint, color = c.text2, style = Type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
            },
        )
        if (text.isNotEmpty()) InkIconButton(DurusIcons.Close, stringResource(R.string.ui2_search_clear), { onText("") }, tint = c.text2)
    }
}
