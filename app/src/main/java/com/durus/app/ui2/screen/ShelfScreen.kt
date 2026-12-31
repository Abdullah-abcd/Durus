package com.durus.app.ui2.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.data.LocalStudy
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.Crossed
import com.durus.app.ui2.design.Durus
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.design.Space
import com.durus.app.ui2.nav.LocalOnline
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.ScreenFrame
import com.durus.app.ui2.nav.ShelfKind
import com.durus.app.ui2.nav.part

@Immutable data class ShelfPageUi(val books: List<BookRowUi> = emptyList(), val scholars: List<NameUi> = emptyList(), val compilations: List<CompilationUi> = emptyList())

class ShelfViewModel(study: Study, language: String, private val kind: ShelfKind) : PageViewModel<ShelfPageUi>(study, language) {
    override suspend fun make(w: Crossed, online: Boolean): ShelfPageUi = when (kind) {
        ShelfKind.BOOKS -> ShelfPageUi(books = bookRows(w, w.shelf.books.keys, language))
        ShelfKind.SCHOLARS -> {
            val lessons = w.shelf.pool.groupingBy { it.scholar }.eachCount()
            // With lessons only; the followed first, then by name. No number: the pool is not the whole catalogue.
            ShelfPageUi(scholars = w.shelf.scholars.values.filter { it.id in lessons }.map { NameUi(it.id, it.name(language), it.ar) }
                .sortedWith(compareBy<NameUi> { !w.person.follows("scholar", it.id) }.thenBy(java.text.Collator.getInstance(java.util.Locale(language))) { it.name.trimStart('\'', '‘', '’', 'ʿ') }))
        }
        ShelfKind.COMPILATIONS -> ShelfPageUi(compilations = w.shelf.compilations.map { CompilationUi(it.id, it.title(language), it.parts, it.seconds.toLong()) })
    }
}

@Composable
fun ShelfScreen(kind: ShelfKind) {
    val (_, page) = pageModel("shelf-$kind") { s, l -> ShelfViewModel(s, l, kind) }
    ShelfContent(kind, page, LocalStudy.current::retry)
}

@Composable
fun ShelfContent(kind: ShelfKind, page: Page<ShelfPageUi>, onRetry: () -> Unit) {
    val hands = rememberHands(); val online = LocalOnline.current
    val p = (page as? Page.Ready)?.value
    ScreenFrame(stringResource(when (kind) { ShelfKind.BOOKS -> R.string.ui2_books; ShelfKind.SCHOLARS -> R.string.ui2_scholars; ShelfKind.COMPILATIONS -> R.string.ui2_compilations })) {
        if (p == null) { otherwise(page, online, onRetry); return@ScreenFrame }
        if (p.books.isEmpty() && p.scholars.isEmpty() && p.compilations.isEmpty()) part("empty") { EmptyState(DurusIcons.Layers, stringResource(R.string.ui2_shelf_empty)) }
        items(p.books, { "b-${it.channel}-${it.id}" }, { "book" }) { b -> Line(b === p.books.last()) { BookLine(b, hands) } }
        items(p.scholars, { "s-${it.id}" }, { "scholar" }) { s -> Line(s === p.scholars.last()) { OpenRow(s.name, { hands.go(Route.Scholar(s.id)) }, icon = DurusIcons.Pen) } }
        items(p.compilations, { "c-${it.id}" }, { "compilation" }) { x -> Line(x === p.compilations.last()) { CompilationRow(x, hands) } }
    }
}

@Composable
private fun Line(last: Boolean, content: @Composable () -> Unit) = Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen)) { content(); if (!last) HorizontalDivider(color = Durus.colors.line) }
