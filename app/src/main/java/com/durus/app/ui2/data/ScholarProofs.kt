package com.durus.app.ui2.data

import com.durus.core.scholar.ScholarFiles
import com.durus.core.scholar.ScholarPage
import com.durus.core.util.Outcome
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Where the biographies and the proofs of the « Savants » project come from. */
fun interface ScholarProofs {
    /** Null: nothing for him, nothing that may be shown, or not readable. The screens work without it. */
    suspend fun page(id: String): ScholarPage?
}

/** Nothing, for everybody, trial versions included. */
object NoProofs : ScholarProofs { override suspend fun page(id: String): ScholarPage? = null }

/** The files `index.json`, `S005.json`… of BatchShuyukh, as they are. [read]: null when there is no such file. */
class FileProofs(private val io: CoroutineDispatcher = Dispatchers.IO, private val onError: (com.durus.core.util.Failure) -> Unit = {}, private val read: (name: String) -> String?) : ScholarProofs {
    override suspend fun page(id: String): ScholarPage? = withContext(io) {
        if (!ID.matches(id)) return@withContext null
        val text = when (val file = outcome("scholar_file") { read("$id.json") }) { is Outcome.Ok -> file.value ?: return@withContext null; is Outcome.Fail -> { onError(file.cause); return@withContext null } }
        when (val page = ScholarFiles.page(text, id)) { is Outcome.Ok -> page.value; is Outcome.Fail -> { onError(page.cause); page.orNull() } }
    }
    private companion object { val ID = Regex("S\\d+") }
}

object Proofs {
    /**
     * THE SWITCH. Showing these proofs waits for the owner's agreement: until then, [NoProofs]. To turn them on, this line only:
     * `val source: ScholarProofs = FileProofs { name -> /* the file received */ }`
     */
    val source: ScholarProofs = NoProofs
}
