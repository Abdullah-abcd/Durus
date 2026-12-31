package com.durus.app.data.catalogdb

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** The published catalogue on the phone. Disposable: a new shape of the tables starts empty and [CatalogStore] fills it again. */
@Database(
    version = CatalogDb.VERSION,
    exportSchema = true,
    entities = [
        ChannelRow::class, VideoRow::class, VideoFtsRow::class, VideoSubjectRow::class, SubjectRow::class, ScholarRow::class, ScholarProofRow::class,
        ScholarTeacherRow::class, ChannelScholarRow::class, BookRow::class, SeriesRow::class, SeriesItemRow::class, CompilationRow::class,
        CompilationSegmentRow::class, LemmaRow::class, LemmaFormRow::class, MetaRow::class,
    ],
)
abstract class CatalogDb : RoomDatabase() {
    abstract fun catalog(): CatalogDao
    abstract fun shelf(): ShelfDao
    internal abstract fun loader(): CatalogLoader

    companion object {
        const val VERSION = 2
        const val NAME = "catalog.db"

        fun build(context: Context, name: String = NAME): CatalogDb = Room.databaseBuilder(context, CatalogDb::class.java, name)
            .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
            .fallbackToDestructiveMigration(true)
            .build()
    }
}

/** Reading only. Extra videos (`extra = 1`) are never in a list. */
@Dao
interface CatalogDao {
    @Query("SELECT value FROM meta WHERE `key` = :key") fun meta(key: String): String?
    /** Null while there is no catalogue. */
    @Query("SELECT CAST(value AS INTEGER) FROM meta WHERE `key` = 'version'") fun version(): Flow<Long?>

    @Query("SELECT * FROM channel ORDER BY name") fun channels(): Flow<List<ChannelRow>>
    @Query("SELECT * FROM channel WHERE id = :id") suspend fun channel(id: String): ChannelRow?
    @Query("SELECT scholar_id FROM channel_scholar WHERE channel_id = :id ORDER BY rowid") suspend fun scholarsOf(id: String): List<String>
    /** Channels whose videos are not here, or not the last ones. */
    @Query("SELECT id FROM channel WHERE file_hash IS NOT NULL AND (loaded_hash IS NULL OR loaded_hash <> file_hash) ORDER BY id") suspend fun channelsToLoad(): List<String>

    @Query("SELECT * FROM video WHERE id = :id AND extra = 0") suspend fun video(id: String): VideoRow?
    @Query("SELECT * FROM video WHERE id = :id AND extra = 1") suspend fun extraVideo(id: String): VideoRow?
    @Query("SELECT * FROM video WHERE id IN (:ids) AND extra = 0") suspend fun videos(ids: List<String>): List<VideoRow>
    @Query("SELECT * FROM video WHERE extra = 0 ORDER BY published_at DESC, id LIMIT :limit") fun latest(limit: Int): Flow<List<VideoRow>>
    @Query("SELECT * FROM video WHERE extra = 0 AND channel_id IN (:channels) ORDER BY published_at DESC, id LIMIT :limit") suspend fun latestOf(channels: List<String>, limit: Int): List<VideoRow>
    @Query("SELECT * FROM video WHERE extra = 0 AND book_id = :book ORDER BY channel_id, lesson_no, published_at") suspend fun lessonsOf(book: String): List<VideoRow>
    @Query("SELECT v.* FROM video_subject s JOIN video v ON v.id = s.video_id WHERE s.subject_id = :subject AND v.extra = 0 ORDER BY v.published_at DESC, v.id LIMIT :limit")
    suspend fun ofSubject(subject: String, limit: Int): List<VideoRow>
    @Query("SELECT * FROM video WHERE extra = 0 AND dup_group = :group") suspend fun copiesOf(group: String): List<VideoRow>

    /** [match] comes from [CatalogStore.search], which writes it for FTS. */
    @Query("SELECT v.* FROM video_fts f JOIN video v ON v.row = f.rowid WHERE f.norm MATCH :match AND v.extra = 0 ORDER BY v.published_at DESC, v.id LIMIT :limit")
    suspend fun search(match: String, limit: Int): List<VideoRow>

    @Query("SELECT * FROM subject ORDER BY ord") fun subjects(): Flow<List<SubjectRow>>
    @Query("SELECT * FROM scholar ORDER BY ord") fun scholars(): Flow<List<ScholarRow>>
    @Query("SELECT * FROM scholar WHERE id = :id") suspend fun scholar(id: String): ScholarRow?
    @Query("SELECT proof FROM scholar_proof WHERE scholar_id = :id ORDER BY ord") suspend fun proofsOf(id: String): List<String>
    @Query("SELECT teacher_id FROM scholar_teacher WHERE scholar_id = :id") suspend fun teachersOf(id: String): List<String>
    @Query("SELECT scholar_id FROM scholar_teacher WHERE teacher_id = :id") suspend fun studentsOf(id: String): List<String>
    @Query("SELECT channel_id FROM channel_scholar WHERE scholar_id = :id") suspend fun channelsOf(id: String): List<String>

    @Query("SELECT * FROM book ORDER BY ord") fun books(): Flow<List<BookRow>>
    @Query("SELECT * FROM series WHERE book_id = :book ORDER BY id") suspend fun seriesOf(book: String): List<SeriesRow>
    @Query("SELECT * FROM series_item WHERE series_id = :id ORDER BY lesson_no") suspend fun seriesItems(id: String): List<SeriesItemRow>
    @Query("SELECT * FROM compilation ORDER BY ord") fun compilations(): Flow<List<CompilationRow>>
    @Query("SELECT * FROM compilation WHERE id = :id") suspend fun compilation(id: String): CompilationRow?
    @Query("SELECT * FROM compilation_segment WHERE compilation_id = :id ORDER BY ord") suspend fun segments(id: String): List<CompilationSegmentRow>

    /** Not on the main thread: `Lexicon` is not `suspend`. */
    @Query("SELECT l.* FROM lemma_form f JOIN lemma l ON l.lemma = f.lemma WHERE f.form = :form ORDER BY COALESCE(l.rank, 2147483647), l.lemma")
    fun lemmasOf(form: String): List<LemmaRow>
    @Query("SELECT * FROM lemma WHERE lemma = :lemma") suspend fun lemma(lemma: String): LemmaRow?
}

/** Writing: [CatalogStore] only, always inside its transaction. */
@Dao
internal interface CatalogLoader {
    @Query("DELETE FROM video WHERE channel_id = :channel AND extra = 0") fun deleteVideosOf(channel: String)
    @Query("DELETE FROM video_subject WHERE video_id IN (SELECT id FROM video WHERE channel_id = :channel AND extra = 0)") fun deleteSubjectsOf(channel: String)
    @Query("DELETE FROM video WHERE id = :id") fun deleteVideo(id: String)
    @Query("DELETE FROM video_subject WHERE video_id = :id") fun deleteSubjectsOfVideo(id: String)
    @Query("DELETE FROM video WHERE extra = 1") fun deleteExtra()
    @Query("DELETE FROM video_subject WHERE video_id IN (SELECT id FROM video WHERE extra = 0 AND channel_id NOT IN (SELECT id FROM channel))") fun deleteOrphanSubjects()
    /** Channels that left the white list. */
    @Query("DELETE FROM video WHERE extra = 0 AND channel_id NOT IN (SELECT id FROM channel)") fun deleteOrphans()
    @Query("SELECT id FROM video WHERE id IN (:ids)") fun present(ids: List<String>): List<String>

    @Insert fun videos(rows: List<VideoRow>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun videoSubjects(rows: List<VideoSubjectRow>)

    @Query("SELECT id, loaded_hash AS hash FROM channel") fun loadedChannels(): List<Loaded>
    @Query("DELETE FROM channel") fun clearChannels()
    @Query("DELETE FROM channel_scholar") fun clearChannelScholars()
    @Query("DELETE FROM subject") fun clearSubjects()
    @Query("DELETE FROM series") fun clearSeries()
    @Query("DELETE FROM series_item") fun clearSeriesItems()
    @Query("SELECT * FROM scholar") fun allScholars(): List<ScholarRow>
    @Query("DELETE FROM scholar") fun clearScholars()
    @Query("DELETE FROM scholar_teacher") fun clearTeachers()
    @Query("DELETE FROM scholar_proof WHERE scholar_id NOT IN (SELECT id FROM scholar)") fun deleteOrphanProofs()
    @Query("DELETE FROM scholar_proof WHERE scholar_id = :id") fun deleteProofs(id: String)
    @Query("UPDATE scholar SET bio_fr = :fr, bio_en = :en, bio_ar = :ar, loaded_hash = file_hash WHERE id = :id") fun scholarPage(id: String, fr: String?, en: String?, ar: String?)
    @Query("DELETE FROM book") fun clearBooks()
    @Query("DELETE FROM compilation") fun clearCompilations()
    @Query("DELETE FROM compilation_segment") fun clearSegments()
    @Query("DELETE FROM lemma") fun clearLemmas()
    @Query("DELETE FROM lemma_form") fun clearForms()

    @Insert fun channels(rows: List<ChannelRow>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun channelScholars(rows: List<ChannelScholarRow>)
    @Insert fun subjects(rows: List<SubjectRow>)
    @Insert fun series(rows: List<SeriesRow>)
    @Insert fun seriesItems(rows: List<SeriesItemRow>)
    @Insert fun scholars(rows: List<ScholarRow>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun teachers(rows: List<ScholarTeacherRow>)
    @Insert fun proofs(rows: List<ScholarProofRow>)
    @Insert fun books(rows: List<BookRow>)
    @Insert fun compilations(rows: List<CompilationRow>)
    @Insert fun segments(rows: List<CompilationSegmentRow>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun lemmas(rows: List<LemmaRow>)
    @Insert(onConflict = OnConflictStrategy.IGNORE) fun forms(rows: List<LemmaFormRow>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) fun meta(row: MetaRow)
    @Query("DELETE FROM meta WHERE `key` = :key") fun clearMeta(key: String)
}

data class Loaded(val id: String, val hash: String?)
