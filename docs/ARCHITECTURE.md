# Durus — architecture

Serves the goal at the top of `CLAUDE.md`: the family learns, memorises and practises without effort.

Goal: a codebase that stays clean while features keep being added. Simple, no heavy frameworks
(no Hilt, no Room/KSP: plain SQLite with migrations, manual dependency graph).

## Layers

```
ui/            Compose screens. One folder per screen, each with its own ViewModel when it has state.
  navigation/  Navigator (back stack) — the only place that knows about screens.
  components/  Reusable widgets (cards, rows, thumbnails, mini player).
player/        Playback queue (Playback), service (PlaybackService), stream resolution,
               segment skipping (SponsorBlock), future video effects (face blur overlay).
  engine/      StreamEngine interface. NewPipeEngine today; yt-dlp fallback later.
data/
  db/          Database (SQLiteOpenHelper + versioned migrations) and one DAO per table.
  source/      Network sources: RSS feeds, NewPipe (channels, playlists), whitelist, SponsorBlock, GitHub.
  repo/        Repositories = the API the UI uses. They expose StateFlows that update after writes,
               so screens refresh by themselves (no manual "reload" calls between layers).
  model/       Plain data classes.
core/          AppGraph (creates and holds the single instances), Http, Settings keys.
update/        In-app updater (PackageInstaller sessions).
work/          Background jobs (WorkManager): new-video notifications, downloads.
```

Rules:
- UI never touches the database or the network directly: always through a repository.
- Repositories never touch Compose. Sources never know about each other.
- New feature = new source/repo/screen files, not more code in existing big files.
- Every user-visible string in res/values (en), values-fr, values-ar.
- Performance: lists are lazy, heavy work on Dispatchers.IO, no network call per visible item.

## Extension points (planned)
- `StreamEngine`: add yt-dlp (self-updating) as automatic fallback.
- `SegmentSkipper`: SponsorBlock now, later "music segments" from our own detection.
- `VideoOverlay`: drawn over the player; the face-blur feature plugs in here and chooses which faces
  to hide from the user's setting (user is a man -> blur women; user is a woman -> blur men).
- `TranscriptProvider`: YouTube captions now, our own transcripts later (search, Arabic learning).
- `Catalog`: whitelist today; per-scholar sections, categories and levels later.
