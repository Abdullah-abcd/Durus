package com.durus.core.rank

import com.durus.core.util.Clock
import java.time.LocalDateTime
import java.time.ZoneId

val PARIS: ZoneId = ZoneId.of("Europe/Paris")

fun at(local: String, zone: ZoneId = PARIS): Long = LocalDateTime.parse(local).atZone(zone).toInstant().toEpochMilli()
fun clockAt(local: String, zone: ZoneId = PARIS): Clock = at(local, zone).let { ms -> Clock { ms } }

/** Thursday 24 December 2026, noon. */
val NOON = clockAt("2026-12-24T12:00")

fun video(
    id: String,
    visual: String = "V",
    channel: String = "c-$id",
    scholar: String? = null,
    min: Int? = 10,
    date: String? = null,
    book: String? = null,
    lesson: Int? = null,
    level: Int? = null,
    subjects: List<String> = emptyList(),
    group: String? = null,
    languages: List<String> = emptyList(),
    playlist: String? = null,
    pos: Int? = null,
    official: Boolean = false,
) = RankedVideo(
    id, channel, scholar, Visual.of(visual), min?.times(60), date?.let { at("${it}T12:00") / 1000 }, book, lesson, level,
    subjects, group, languages, playlist, pos, official,
)

fun book(n: IntRange, channel: String = "ch", book: String = "tawhid", visual: String = "V") =
    n.map { video("L$it", visual, channel, "S1", book = book, lesson = it, subjects = listOf("aqida")) }

fun begun(id: String, sec: Int = 300, updated: Long = 0, group: String? = null) = Watched(id, sec * 1000L, false, updated, group)
fun finished(id: String, group: String? = null) = Watched(id, 600_000, true, 0, group)
fun ids(videos: List<RankedVideo>) = videos.map { it.id }
