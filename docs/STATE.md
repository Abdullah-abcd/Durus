# Durus — project state (handoff file)

**Goal (fixed point, `CLAUDE.md`):** everyone in the owner's family helps one another, shares and loves knowledge, memorises and practises it,
learns Arabic, and becomes a scholar, without effort. This file is the history and state.

Read this first in any new session. Last update: 2026-12-20.

## T-066 (29/12) : Coran dans l'ancienne page aussi (pas publié)
`ui/quran/QuranScreen.kt` : continuer, 114 numéros à un appui, sourate suivante enchaînée ; règles communes `data/repo/QuranRules.kt`
(détails `docs/refonte/DEMANDES-9.md`). Essai `coran_hors_ligne` adapté, pas encore lancé ; rien vu sur un téléphone.
CI « niveaux+coran » en échec sur 2a52140 (2 scènes) : remis la voix à choisir après une sourate cherchée, et la ligne « Coran et récitations »
au-dessus des numéros. Tests JVM verts ; scènes pas rejouées sur émulateur.

## T-068 (29/12) : publication de la nouvelle interface pas préparée, défaut NON changé
- Bloquant : aucune branche `catalog` publiée. « Durus essai » portait son catalogue (`assets/catalogue.zip`, 12 Mo) ; l'application publiée n'en a pas :
  « Aujourd'hui » resterait sur « Les leçons arrivent », sans livres. `catalog.yml` n'est pas sur `main` (lancement à la main impossible tant qu'il n'y est pas),
  n'a jamais tourné ici, et publier la branche demande son oui.
- Absent de la nouvelle interface : chaînes suivies et cloche, playlists et vidéos aimées, historique (et l'effacer), signaler une vidéo/chaîne/savant,
  son seul, boutons de saut, petite fenêtre, lecture auto, boutons d'épisode, SponsorBlock, dossier des téléchargements, genre, réouverture après mise à jour,
  nouveautés, téléchargement d'une playlist. Les données restent dans le téléphone (ancienne interface intacte).
- Suite proposée : publier le catalogue, puis une entrée « Ma liste et réglages d'avant » qui réutilise les anciens écrans, puis le défaut (commit à part).
- Vérifié : tests core/app, `test_nouvelle.py`, `assembleRelease` avec et sans R8 (`verifie_r8.py` : tout est là). Rien sur un téléphone.

## T-067 (29/12) : compilations sur « Aujourd'hui » (nouvelle interface)
Bloc « Après ta journée » en bas de `ui2/screen/TodayScreen.kt` (`afterDay` dans `TodayState.kt`) ; essais JVM et faux téléphone verts, pas vu sur un vrai téléphone.

## Vision
A YouTube alternative for Muslims, starting with a **personal app** (owner + family) that shows only
whitelisted channels of Salafi scholars (Saudi + well-known international, e.g. Sheikh Raslan),
with **no ads**, **background audio**, Netflix-style home and "Continue watching".
Owner: Abdullah (GitHub: Abdullah-abcd). Speaks French (prefers answers in French), knows English.
Builds everything with Claude, has only an Android phone (may buy an iPhone later). Wants zero
maintenance effort: the only acceptable action is tapping "Install" on an in-app update.

## Key decisions
- Native Android app (Kotlin, Jetpack Compose, Media3). Repo: github.com/Abdullah-abcd/Durus (public, GPL-3.0).
- YouTube engine: NewPipe Extractor (JitPack), pinned in `app/build.gradle.kts`. The workflow
  auto-upgrades it every 6 h to the latest release tag, builds and publishes.
- Playback like NewPipe: video-only + audio streams wrapped in DASH manifests,
  `YoutubeHttpDataSource` ported from NewPipe to Media3. Max 720p, avc1 > vp9 > av01.
- Background: when the app is not visible, the video track is disabled (audio only, less data).
- Whitelist: `data/whitelist.json`, bundled in the APK and re-downloaded from the repo at each refresh.
  Rule: official channels always allowed; non-official only if created before 2022-11-30.
- Feed: YouTube RSS per channel (`/feeds/videos.xml?channel_id=`), fast, parallel (8 at a time).
- Storage: plain SQLite (`Store.kt`): channels, videos, per-video progress, list contexts.
- "Continue watching" = list contexts (`pl:<url>`, `ch:<id>`, `v:<id>`) with index + position;
  next episode stays inside the same list, never jumps elsewhere.
- Updates: app reads GitHub `releases/latest` (tag `v<versionCode>`), downloads APK, opens installer.
- Signing: keystore created by CI on first build, encrypted with repo secret `DURUS_KEY_PASSWORD`,
  then committed (`app/durus.jks`). Never put passwords in code.
- Public version later = website with official YouTube player (users block ads with Brave).
  Do NOT distribute an ad-free YouTube app publicly (Vanced was shut down by Google).

## Coran sans savoir lire (29/12, T-066, pas publié)
Un appui joue et la suite s'enchaîne ; un seul filtre « sourate entière » (`SurahPick`), disponibilité mesurée dans
`assets/quran_dispo.tsv`, signalement seul des échecs. Choix et limites : `docs/refonte/DEMANDES-9.md`. Reste : téléphone virtuel, vrai téléphone.

Retours d'un testeur (29/12) : détail des signalements sans texte d'erreur (`core/Problem.kt`, filet `core/Scrub.kt` sur tout envoi
automatique) ; `SurahPick` refuse répétitions, parties et sourates enchaînées (783 titres rejoués : aucun refus de plus ; 2 déjà refusés retirés
de `quran_dispo.tsv`) ; ancien Coran sans internet : téléphone seulement ; « Coran » en haut d'Aujourd'hui. Pas vu sur un vrai téléphone.
`docs/nouveautes.txt` pas écrit : la famille ne voit pas la nouvelle interface.

## Status
- [x] V1 code written (all files in this repo).
- [x] First push to GitHub (2026-12-20).
- [x] Secret `DURUS_KEY_PASSWORD` created (always give the owner direct links).
- [x] First CI build succeeded (run 2, release v2, APK durus-1.0.2.apk). Signing key committed
      encrypted by CI. Build report on branch `ci-report` (status.txt + build.log).
      Harmless warnings: D8 "kotlin metadata" (Kotlin 2.4 newer than AGP 8.7's R8).
- [x] Owner installed and tested (2026-12-20): home, 4 channels, playback without ads, resume
      position, Continue watching (single videos and playlists, stays in playlist) all OK.
      Engine auto-upgrade worked (v0.27.1 -> v0.27.2, release v3) and in-app update worked.
- [x] Audio-only switch made instant (video track disabled instead of reloading), choice remembered,
      thumbnail shown instead of black screen.
- [x] Background audio with screen off confirmed, lock screen controls OK.
- [x] -15 s / +15 s buttons in notification + lock screen (custom session commands), release v5.
- [x] In-app update hung on Android's installer screen (ACTION_VIEW). Replaced by PackageInstaller
      session API (InstallReceiver) + USER_ACTION_NOT_REQUIRED (silent updates once Durus is the
      installer of record). Version shown next to the title. Owner must install this build once
      from the direct link, since older builds still use the old method.
- [x] Channel list comes from the owner's private repo Abdullah-abcd/BatchShuyukh- (pipeline on
      GitHub Actions, daily). Its output/whitelist.json (plain array) was copied into
      data/whitelist.json (1153 channels, 2026-12-20). Discovery still running there:
      re-copy when it grows (or automate later with a token).
- [x] Home grouped by scholar (dedicated_to, else single scholar, else "Several scholars"),
      Haram imams' rows last and excluded from "Latest lessons". Scholar page lists his channels.
- [ ] BatchShuyukh list problem (2026-12-20): ~half of "valide" channels are homonyms accepted on
      name alone (rule effective=max(rate,0.5) when the channel name contains a scholar's name),
      e.g. "الفنان حسين الشيخ" (artist) under Imam Housayn Al ash-Cheikh (group C), random people
      under 'Oubayd Al-Jabiri and Ahmad An-Najmi (group A). Owner sends a fix prompt to the other
      chat; do NOT edit that repo from here. Also asked them: avatar URL + real official/subtitle data.
      Then re-copy output/whitelist.json and read an "avatar" field in Whitelist.parse.
- [x] Refresh: active channels every time, inactive ones weekly (kv "rss:<id>"), progress shown.
- [ ] Replace test channels with the real list (see docs/channel-research-prompt.md).

## Done in v9 (1.0.9)
Clean-architecture refactor (docs/ARCHITECTURE.md) merged: AppGraph, DB v2 + DAOs, sources, repositories,
StreamEngine/FallbackEngine, SegmentSkipper, Navigator/PlayActions, one folder per screen.
New features: favorites (videos, playlists, channels) on home, Settings screen (audio by default,
SponsorBlock on/off, gender for future face blur), SponsorBlock auto-skip, offline title search.
Token budget: owner is short on tokens. Work in few careful steps, small edits, no agents.

## Done in v11 (1.0.11)
Bottom tabs (Home, Scholars, My list, Settings). Home: Continue, Watch later, From subscriptions,
Favorites, Latest, Scholars bubbles (See all), Sciences and Subjects chips (keyword topics, Topic.kt),
6 scholar rows + See all. One-tap Watch later badge on every thumbnail. Subscribe button on channels
(Favorite.Kind.CHANNEL). Share button (youtu.be link). Durus offered for opening/sharing YouTube links.
Channel icons fetched lazily (ensureAvatars) and cached; channels sorted official > video_count.
Whitelist re-copied from BatchShuyukh (1523 channels, with video_count).
Opening shared links directly in Durus needs our own verified domain (GitHub Pages) — later.

## Done in v12 (1.0.12)
Themes black/gold and white/gold (Settings > Appearance, default = like the phone). Official badge
(gold 8-point star, ic_official) for channels flagged official. Publish date under videos
(QueueItem now has channelId + publishedAt). Video counts on channels. Channel bar + Subscribe under
the player. Refresh skips channels checked < 10 min ago, one refresh at a time (Mutex).
RefreshWorker every 30 min: refresh, notify new videos of subscriptions, notify app updates.
Update install: confirm screen handed to the visible activity + notification (fixes random failures).
Topics are keyword-based (stopgap): to be replaced by AI/transcript classification later.

## Done in v13 (1.0.13)
Subtitles: human tracks first, automatic only for languages without one (max 6), big bold style
(CaptionStyleCompat, 7.5% size), default language = phone > en > ar, on/off switch in player.
Compact SubscribeButton (channel screen + player), short ages ("3 j") via MetaLine, home sections in
soft rounded blocks (sectionTop/sectionBottom). Whitelist = cleaned BatchShuyukh list (345 channels,
with avatars, 2 official).

## Done in v14 (1.0.14)
Playback broke in v13 (most videos): subtitle tracks merged into the source; a failing subtitle
download failed the whole video. Fix: setTreatLoadErrorsAsEndOfStream(true) + automatic retry without
subtitles (Playback.withoutSubtitles). NOT yet confirmed by owner on device.
Long-press menus (Continue, Watch later, Favorites: remove / share). SubscribeButton fixed size with
margin. Channel bar falls back to channelId when the channel is not whitelisted. "Playlist: ..." chip
in player when playing from a playlist (detecting playlists of a single video is not feasible cheaply).
Update: banner explains the app will close; UpdatedReceiver (MY_PACKAGE_REPLACED) notifies "up to date, tap to reopen".

## Done in v15 (1.0.15)
Search = in-memory SearchIndex (data/search): normalized Arabic/Latin, all words any order, 1-letter
typos, article "ال" ignored, topic synonyms (mariage -> الزواج), only whitelisted channels, history of
searches that led to a click (kv search_history). SaveableStateHolder per back-stack entry keeps
search text and scroll positions. New video stops the old one first; no player controls on error,
clear Retry button. Extra fallbacks: dashMpdUrl, hlsUrl (recent live recordings). Channel bar works
for any video (resolveChannel/avatarOf). Playlist suggestion under single videos (playlistOf: ranks
channel playlists by title similarity, checks up to 6, cached in kv plof:<id>). Long-press menus with
icons. Update: download progress bar, install notification only when app is in background.
Owner reported failing video: https://youtu.be/mo7TSY0ySdM (Tafsir Ibn Kathir 245) — fix unverified.

## Done in v16 (1.0.16)
Playback.UiState.playing (what the player holds) vs context (what the screen shows): the old video keeps
playing until the new one is ready; on failure it stays in the mini player (also shown on the player
screen), the video area shows only the new video's loading/error. Playlist suggestion runs only after
the video started, with a "looking for a playlist" indicator. Playlist page highlights (gold) and
scrolls to the playing video / the video you came from (PlaylistPage.highlight). Videos of channels that
left the whitelist are deleted from the feed at refresh.

## Done in v17 (1.0.17)
Retries: attempt 0 normal, 1 no subtitles, 2 safe mode (muxed progressive, else avc<=480); error screen
shows a small technical code. Subtitles: original (spoken language) + other human tracks + YouTube
translations fr/en (tlang=). Own CC button over the video (tap on/off, long press = language menu,
choice remembered in kv subtitle_language); player's own subtitle button hidden. Listening mode =
headphones icon in the player top bar (switch rows removed). Back: previous screen > Home tab >
scroll Home to top > exit. Gold scroll bar (Modifier.scrollbar) on long lists. Playing video
highlighted in search/topic/channel lists (rememberPlayingId).
Owner: video https://youtu.be/mo7TSY0ySdM works alone but failed from a playlist (unverified fix).

## Done in v20 (1.0.20)
Clips tab (YouTube shorts detected via RSS /shorts/ links, DB v3 column `short`; shorts excluded from
normal rows; VerticalPager, queue key "shorts" excluded from Continue; pauses when leaving).
Tabs: Home, Clips, Scholars, My list; Settings = gear on Home. Scholars tab search with NameMatcher
(phonetic Latin + Arabic, aliases from data/scholars.json copied from BatchShuyukh). What's new popup:
data/whatsnew_<lang>.txt shown once per version -> UPDATE THESE FILES AT EACH RELEASE.
Whitelist re-copied (334 channels).

## Done in v21 (1.0.21)
Update notification -> ACTION_INSTALL_UPDATE -> Home + Updater.installRequested -> check & install.
Clips: NewPipeSource.channelShorts (Shorts tab) for subscriptions + most active channels (max 40,
every 12 h per channel, kv shorts:<id>); ClipsRanker (subscriptions, watched channels/topics, freshness,
hourly shuffle). What's new popup only appears from the 2nd version after v20 (first run stores version).

## Done in v23 (1.0.23)
Freeze/ANR fix: SQLite WAL + subtitle language kept in SettingsRepository (no main-thread kv reads in
Playback). Engine cache (StreamInfo 30 min, 20 entries) + Playback prefetches the next item of the list.
Clips: autoplay when returning, mini player hidden on Clips tab, right-side actions (channel avatar,
like, share, restart), always-visible Slider seek bar, subscribe with spacing. No phone notifications for
new videos anymore (update notifications kept): bell with badge on Home -> InboxScreen (kv inbox_seen).
Idea noted: prefer clips showing a scholar's face (needs on-device face detection, with the blur feature).

## Done in v24 (1.0.24)
OPEN BUG: app crashed in background (clip paused, switched app) and then crashed at every launch until
"clear storage" (cause unknown). Added CrashReporter: uncaught-exception file + Android ANR exit info,
shown at next launch with a Share button (owner sends the report); crash-loop self-repair (2 quick
crashes: delete cached whitelist, videos table, shorts queue). Clips: ClipsViewModel keeps the list
stable (the reshuffle caused wrong title/channel after coming back), black background + no thumbnail
behind the playing clip, slim custom seek bar (tap/drag, start = exactly 0), restart button removed,
scholar portrait with gold ring (CatalogRepository.scholarOf) -> bottom sheet with his channels,
clips replay once then go next.

## Done in v25 (1.0.25)
Clips: ScholarMedallion (ui/scholar, mosque-door ArchShape, photo if known else Arabic family name) ->
bottom sheet ScholarBio (birth/death/bio/studied/teachers/ijazat/teaches from data/scholars.json, filled
later by BatchShuyukh) + his channels. Channel bubble with subscribe "+" on it. End of clip setting
(ClipEnd STOP default / NEXT / REPEAT, cycle button), replay button when ended (UiState.ended).
Longer seek bar. Player: "Not part of a playlist" when search finds nothing.
Not feasible yet: finding the long video a clip comes from (later: match clip speech to transcripts).

## Done in v27 (1.0.27)
Header wordmark (gold book + serif "Durus" + دروس), ic_clips tab icon, subscribe pill under channel
picture in clips, scholarOf only when the title names him or the channel is official+dedicated (a wrong
name was shown on a Quran recitation), medallion falls back to the official dedicated channel picture.

## Done in v29 (1.0.29) — downloads + offline (run 28 failed on an import)
- Logo: the first "u" of "Durus" is a drawn open book (Canvas), دروس under it (HomeScreen Wordmark).
- DB v4 table downloads; data/model/Download.kt; DownloadDao; data/download/DownloadStorage.kt writes
  <folder>/<scholar>/<channel>/<title> [id].m4a/.jpg/.vtt — default MediaStore Download/Durus/..., or a
  folder picked in Settings (SAF tree, persisted permission; settings.downloadFolder).
- work/DownloadWorker.kt: WorkManager unique "downloads", foreground dataSync notification, one at a
  time, sound fetched in 4 MB ranges through YoutubeHttpDataSource; NewPipeSource.downloadInfo picks the
  progressive m4a + original VTT. DownloadRepository (StateFlow, enqueue/delete/local).
- Playback plays the local file when complete (Playback.localSource) → works offline, no data.
- UI: DownloadButton in player bar, long-press "Download" on channel/playlist rows (videoMenu),
  "Download all" on playlist + channel (ChannelViewModel.allVideos loads every page), Downloads section
  in My List grouped by scholar, core/NetworkState → OfflineHome (only downloads + local search).
- Not yet: download in video (only audio+image+subs, by design), pause/cancel per item.

## Done in v31 (1.0.31) — crash fixes + owner requests (run 30 failed: setter placement)
- Crash loop cause (very likely): WorkManager foreground service for downloads (crash in
  SystemForegroundService kills the process, and WorkManager restarts the job at every launch).
  DownloadWorker no longer uses setForeground; resumable (bytesDone saved per 4 MB chunk, file reopened
  in append "wa"), 3 tries then FAILED (failures stored in downloads.size column). Manifest FGS entries removed.
- CrashReporter: also writes Download/Durus/durus-crash-<date>.txt (MediaStore) — owner can read it when
  the app will not open. Self-repair: 1st quick crash cancels all WorkManager work + fails queued
  downloads; 2nd clears whitelist cache/videos; 3rd clears contexts.
- Subtitles were empty: web-client timedtext links need a PO token now. data/source/SubtitleSource asks
  youtubei/v1/player as the ANDROID client (v20.10.38) for captionTracks, fmt=vtt (+tlang). Engine fetches
  it in parallel (CompletableFuture), falls back to NewPipe links. Not verifiable from the sandbox.
- Titles: data/translate/TitleTranslator (Google gtx endpoint, POST, batches of 40, DB v5 table
  translations, 2 min pause on failure, original shown meanwhile). rememberTitle() in VideoCard/VideoRow/
  MiniPlayer/player/clips. Setting titleLanguage (null/fr/en; default = phone language if fr/en).
- Player: next/previous hidden; GestureDetector on PlayerView (double tap ±15 s, long press 2× until
  release, single tap toggles controls); SpeedButton (Playback.speed/setSpeed).
- VideoCard/VideoRow take item: QueueItem → long-press menu download / watch later / share everywhere.
- Home: header order search, bell, settings; PullToRefreshBox; Downloaded row. Thumbnail progress dot.
  SubscribeButton text centred (LineHeightStyle). Wordmark redrawn (pages = arms of the u, darker cover).
- Updater.downloadAndInstall re-checks the latest release first.

## Done in v33-34 — automation + owner requests
- core/Telemetry: crash/ANR (auto at next start, no dialog), reports and diagnostics POSTed to ntfy.sh topic
  durus-inbox-02de390d56c4. .github/workflows/automation.yml (hourly): copies them into branch `inbox`
  (reports.jsonl) → READ IT at the start of each session: `git fetch origin inbox && git show origin/inbox:reports.jsonl`.
- Same workflow: scripts/dump_clients.py copies yt-dlp's INNERTUBE_CLIENTS into data/innertube_clients.json.
  SubtitleSource tries those clients (last good first), checks real VTT text, remembers the winner (kv
  subs_client), sends a "diag" once a day when all fail. First run showed our hardcoded ANDROID 20.10.38
  was stale (yt-dlp: 21.26.364) — probable cause of empty subtitles.
- Report dialog (ui/report): VIDEO/CHANNEL/SCHOLAR with fixed reasons + optional text; MoreMenu "⋮" in
  player (share+report), channel, scholar; "Report" in every video long-press menu.
- Player: full screen (button + landscape), PlayerView.performClick removed (it toggled controls twice).
- Updates: Updater.prefetch downloads the APK when found (RefreshWorker + home banner), install reuses it.
  UpdatedReceiver reopens the app when SYSTEM_ALERT_WINDOW granted (Settings switch), else notification.
- TitleText: tiny Translate icon after translated titles. Launcher: black background, gold gradient
  book-u + 8-point star; ic_launcher_monochrome; Wordmark gets the star too.

## Done in v35 — custom controls
ui/player/PlayerControls.kt (Media3 controller off), speed cycle (settings.speedSteps), skip buttons
optional, player top bar like+share+⋮, long-press menu shows full title.

## Done in v36 (pushed; check ci-report)
- player/Captions.kt: subtitles drawn by the app (CaptionOverlay in PlayerScreen), VTT parser with
  dedupe of YouTube rolling lines; tracks from SubtitleSource (+ local download .vtt). Engine no longer
  adds subtitle sources; ExoPlayer text disabled.
- ui/player/PlayerSettingsSheet.kt (gear, top right next to CC): quality (settings.maxQuality),
  audio language (NewPipeEngine.audioChoices/audioLanguage, original preferred, Playback.reload),
  subtitles, speed 1–3×. Speed button alone bottom right, default cycle 1↔1.5.
- Downloads: DB v6 columns collection/collection_title/position (migration after table creation!),
  groups by collection, active first, 5 shown + "Show more", group ⋮ cancel pending / delete all,
  worker stops when row deleted (save() never resurrects). Channel "download all": toast + spinner.
- Updater: version guard (getPackageArchiveInfo), cleanStaleSessions at start, Telemetry "version"
  on each version change with installer name (to explain the "back to v31" bug), 1.8 s message.
- Settings refresh button; rows "Lessons by several scholars" / "Quran and recitations" (last);
  clips show age after channel name.

## Done in v38 (pushed; check ci-report) — Home redesign
- data/islamic/HijriCalendar (ICU Umm al-Qura) + HijriLine under the header; events: Ramadan, last ten,
  Eid al-Fitr, 6 Shawwal, 10 Dhul Hijjah, Arafah, Eid al-Adha, Tashriq, Ashura (9-10), white days.
- ui/home/HomeExtras.kt: ShortsGrid (2×2, oardefault.jpg), BooksRow, MyListChips, ClipsStart (tapped
  clip first in Clips tab, ClipsViewModel.bring). data/islamic/Books.kt + ui/books/BookScreen
  (NewPipeSource.searchPlaylists filtered by whitelist, cached a week in kv "book:<name>").
- Home order: header, Hijri, update, Continue (single videos), clips, Continue series (items>1), chips,
  subscriptions, clips 5-8, latest, books, scholars bubbles, sciences/subjects (byInterest), 3 scholar
  rows by interest + Quran row, see all.
- Scholar door: ScholarsScreen rows, ScholarScreen header, player ChannelBar (scholarOf).
- Owner question answered: keep the golden door with the face (brand + recognisable), it opens the bio.
Ideas not done: popular/oldest sort (decided no: too slow for big channels); channel name translation (no).

## Done in v39 (pushed; check ci-report)
Telemetry works (inbox got "version v37→v38, installer com.durus.app, Android 13 DOOGEE Smini").
- Downloads stuck at 0%: worker resumes from real file size (DownloadStorage.size), progress saved
  every 256 KB, REPLACE policy, failures reported (diag, 5/day). QUEUED shows "Waiting".
- Update: progress -1 = indeterminate bar at once, prefetched APK fills bar quickly; one-time dialog asks
  SYSTEM_ALERT_WINDOW so UpdatedReceiver can reopen the app (kv asked_reopen).
- ControlsHold (gear/cc menus keep controls). Speed persisted (kv speed), old 1.5,1.75,2 steps reset.
- Captions: when tlang gives nothing, translate cues with TitleTranslator.translateLines (gtx), chunked.
- Search fields: clear ×. Clips: SeenClips (kv clips_seen) penalty in ClipsRanker, refreshIfOld (10 min),
  title tap → ClipInfo dialog. PlaylistListRow (long press: download/share/report, translated title).
- ShortsGrid uses maxresdefault zoomed 1.34. My list rewritten (rows + History + downloads last).
- Home: watch later row back (small cards); "See all" → "See more". Book page: Amazon search button.

## Done in v43 (published; run 42 failed on an import)
- data/hub/Hub.kt (T = fr/en/ar text, Section(title, query, keywords), hubs RAMADAN, DHUL_HIJJAH,
  MUHARRAM, VOLUNTARY_FASTING, FIQH, AQIDA, FAMILY, MONEY, PRAYER, HEREAFTER; Hub.of(topic/event)).
  HubRepository: NewPipeSource.searchVideos (whitelist only, kv "hub:<query>" 3 days) + local matches.
  ui/hub: HubScreen (rows) + HubSectionScreen (list). TopicScreen → hub, else rows per scholar.
- data/islamic/EventInfo.kt: about + Arabic text + reference + meaning (own rendering). Texts used:
  2:183, 97:3, Bukhari 1503, Muslim 1164, Abu Dawud 2438, Muslim 1162 (Arafah, Ashura), 108:2,
  Muslim 1141, Tirmidhi 761. ui/home/HijriDialog.kt: month list with arrows, EventDialog → hub.
- Home: eventSection under the date (season ≤ 10 days), endlessFeed at the bottom (3 videos + 4 clips
  blocks, ClipsRanker over CatalogRepository.feedVideos, loads more at the end).
- Book covers: no image source yet (ask the other AI for cover image URLs, field "cover" in Books).

## Done in v46 (published; run 45 failed on a type name) — "keep watching" step
- Playback.continueInSeries: when a single-video context ends, playlistOf() → play next episode of that
  playlist (context "pl:<url>"), toast "Next episode of the series".
- Clips end overlay: "Full lessons of this scholar" → channel page.
- Home: favouriteChannels (2 channels with ≥2 watches in history, CatalogRepository.channelLatest);
  MyListChips removed, subjects/sciences chips moved there. Topics BIOGRAPHIES + HISTORY with hubs.
- EventInfo.sourceLatin under the meaning; "*" estimated dates (event in a month not begun) + footnote.
Ideas offered to the owner for long videos: link clips to their long lesson once transcripts exist
(DurusTranscripts project), series progress goals, "start a series" card from the books.

## Done in v48 (published; run 47 failed on an icon name)
- Playback: UiState.buffering/findingNext, playNext() queue ("Watch after this one" in videoMenu).
- Player: spinner while buffering, EndOverlay (dark, replay, full lessons, finding next), foldable
  queue + recommendations (playlist search by topic keyword cached kv "recpl:", same channel + topic).
- components/Series.kt: isCourse(), PlaylistThumbnail (pile, count band, gold frame + "Course"),
  PlaylistCard; used in PlaylistListRow, Home series (7/24 + bar), hubs (series first), start series.
- Home: update banner first, season row gold bar, "Start a series" (HubRepository.playlists of the
  user's top topic), TopicChips = picture cards with daily rotation, TabReselect scroll to top.
- ShortCell: oar2 → maxres → hq fallback, zoom only for landscape pictures.
- Update: install continues by itself after returning from the overlay permission screen.

## Done in v50 (published; run 49 failed on parameter order)
- Update: downloadAndInstall returns true when handed to Android; banner keeps indeterminate bar 90 s.
- Player page = one LazyColumn (title foldable, channel bar, stickyHeader SeriesHeader with dashes of
  watched episodes, queue list auto-scrolls to current, Playback.queuedIds label, recommendations as
  big cards loading +6 at a time up to 60). ⋮ → Reload (Playback.reload public).
- LocalNav (CompositionLocal) → LongPressMenu shows ScholarMedallion via scholarFor(item).
- scholarLabel(name): "Cheikh/Shaykh <Latin name>" or Arabic name in Arabic UI; used in medallion.
- Clips: speed 1× for SHORTS contexts, hold = 2×, ClipsViewModel.bring inserts after current page.
- settings.episodeButtons (SkipPrevious/SkipNext in PlayerControls). SectionTitle(color=…).

## Done in v51 (published)
- CatalogRepository.recitationIds (Haram imams + Quran-named channels) excluded from topicVideos (unless
  recitations=true), feedVideos, HubRepository (videos/playlists). Quran rows merged into one, reciters
  in turn. QURAN_TOPICS chips (RECITATION, TAJWID, HIFZ, TAFSIR, ARABIC) above it.
- fridaySection (Calendar FRIDAY): Kahf (only reciters, one per reciter first) + khutbas newest first.
- data/hub/Taste: channel/topic weights from history (10 min cache); HubRepository orders by it;
  season row uses Taste.bestSection(hub).
- data/activity/Activity: seconds per day (kv act:yyyy-MM-dd) from the Playback ticker; ui/mylist/Progress:
  ActivityMap (17 weeks, gold levels, 30-day count, streak), MySeries (LibraryRepository.allSeries,
  watched ≥90%), badges per Topic.
- Owner ideas NOT done on purpose: locking episodes / one per day (would push people back to YouTube);
  advice given instead. When BatchShuyukh gives a reciter/scholar role, use it for recitationIds.

## Done in v53 (published; run 52 failed on a name clash)
- Updater.download: synchronized lock (prefetch and Install raced on the same .part → slow, errors,
  broken file → silent install failure); checks length and apkVersion before install.
- Clips: rememberUpdatedState(clips/queue) in the settled collector (stale list played wrong clip),
  start request = (page, nanoTime), playPage() checks video id; spinner; ClipInfo has door + actions.
- CatalogRepository.isRecitation(v): title words first (lesson words → lesson, recitation words →
  recitation), else channel; topicVideos(recitations=…) filters by it; feed & hubs too.
- SectionTitle(leading=…) + SectionIcon; scholar rows show door + scholarLabel; channel rows avatar.
- MenuAction(separated); VideoCard puts separated actions last; LibraryRepository.removeFromHistory.
- Settings gear on Scholars and My list; Book.after shown on cards and book page.

## Done in v55 (published)
- Player: PlaylistSuggestion chip "Found playlist" → Playback.enterSeries (same video, no reload);
  queue = inner LazyColumn 380 dp; seek hint accumulates; controls hidden when ended; EndOverlay outlined
  buttons + next Book (Book.after) at the last episode; "Recommended" header + hint.
- Watch later: context key Playback.WATCH_LATER ("wl") from Home/My list; finishedFromWatchLater →
  8 s bar "remove?" under the video.
- Clips: follow-player effect only when ctx.items === queue.items (fixes wrong clip/title), ClipBoost
  "2× ▶▶", gold spinner, centred subscribe text; MiniPlayer opens Clips tab for SHORTS.
- Books: scholarLabel on each explanation; BuyDialog (country Amazon, Arabic / translation / sharh).
- ic_quran.xml (book on a rahl) for the Quran part; SectionIcon in My list; ActivityMap paged from first
  use (Activity.firstDay, act_first), today outlined; MySeries "N lessons left" next-step card.

## Planned design: compilations (owner asked)
Format (data/compilations.json in this repo, served like the whitelist): [{id, title, keywords[],
segments:[{v: videoId, s: startSec, e: endSec, label?}]}]. Produced offline by the owner's other Claude
project from transcripts (Claude alone would invent timestamps). App: segment playback (jump to s, next
at e), shown first in search when keywords match, shareable link. User-made items stay local; sharing
via a link that carries the small JSON. Claude/ChatGPT round trip without API cost: app copies the prompt
and opens the user's app; result comes back via Android share sheet (SEND intent) into Durus.

## Next (in order)
3. Compilations player once data/compilations.json exists. 4. yt-dlp fallback engine. 5. Face blur via VideoOverlay (uses settings.gender).

## Roadmap
- V1 (MVP): scholars, up to date, no ads, background audio, Continue, resume position, one-tap updates.
- V1.1: yt-dlp fallback that self-updates (youtubedl-android) when NewPipe breaks; new-video
  notifications; SponsorBlock on by default (sponsor, selfpromo, interaction, intro, outro;
  data is CC BY-NC-SA, attribute it).
- V2: sections (per science, per scholar, short/long, subtitled, beginner), favorites one tap to home,
  pinned playlists, offline mode (audio + thumbnail + big transcript on darkened looping landscape
  background, 1–3 clips 480p, ~10–30 MB), WhatsApp share links (small GitHub Pages site).
- V3: transcripts (human subs > OCR of burned-in subs > ASR, Quran/hadith snapped to canonical text),
  semantic search jumping to the right second, ready-made compilations (list of videoId/start/end),
  "Ask Claude/ChatGPT" (user's own app; returns a deep link to a compilation), auto "shorts" by topic.
- V4: Arabic learning: dual subtitles (bold Arabic with tashkeel + EN/FR), tap a word
  (quick translation / Arabic definition / definition translated), built-in Anki
  (screenshot + sentence audio + subs + word data; intervals 30 min, 1 d, 5 d, 13 d, then x2.5;
  fail -> 30 min, then 70% of previous interval), per-video Arabic level and "% understood",
  i+1 stories and conversations via the user's own Claude/ChatGPT, halal filter.
  Owner has another project building an Islamic-books word frequency list: reuse it.
- V5: website for iPhone/public, business & health channels (whitelist, no music, men-only/women-only),
  title translation (on-device), automatic face blurring for non-scholar videos (on-device,
  "live" or "pre-scan" mode, results shareable), iPhone app options.

## Files
- `app/src/main/java/com/durus/app/` — `data/` (Feed, Store, Whitelist, Models), `player/`
  (Playback queue, PlaybackService, StreamResolver, YoutubeHttpDataSource), `ui/` (screens),
  `update/Updater.kt`, `net/Http.kt`.
- `.github/workflows/build.yml` — tests, build, build report; publishes nothing. `release.yml` — the only one that publishes (docs/refonte/PUBLIER.md).


## Done in v57 (published; v56 failed on icon imports)
- Autoplay setting (kv "autoplay", default on). Playback.upNext countdown (5 s series / recommended via
  `Playback.recommendedNext` set by PlayerScreen; 4 s for watch later with big "remove" button). UpNextOverlay in
  the video box (fullscreen too). In a playlist: next directly.
- Auto-repair: `Playback.playOrRecover()` (IDLE/error → reload; not playing after 3 s → reload), ticker watchdog
  (buffering > 10 s → reload, max every 30 s). Play button uses it. ⋮ Reload last, separated.
- Recommendations: Recs(precise ≤5, shorts 4, playlists (+ "contains this video"), more, forYou). Title search
  `subjectQuery()` via newPipe.searchVideos cached kv "recq:" 3 days.
- Captions hidden at end; end buttons: full lessons first, gold next book below.
- Home: `rememberCached(key, initial, keys…)` (MemCache, in memory) for all Home lists + event/friday; feedBlocks saveable.
- Found playlist opens unfolded (Playback.openedSeries).
- Clips: thumbnail under transparent PlayerView until first frame; pause on Home request; ClipPositions.
- EventDialog redesigned (IslamicStar ornament, Hadith/Verse label, translation); pill with arrow.
- BuyDialog: SIM/network country, icons, FR/EN versions, "book + explanation of <scholar>" per scholar.
- ActivityMap: month contour lines.


## v61 (published; v58-60 failed on small compile errors)
- Path ("Ton parcours", ui/home/Journey.kt): left book (pinned books or last book explanation; pager over the
  explanations of that book, last watched first), right series (pinned ≤3 or last real course). Nothing started:
  Courses.bookSuggestion / Courses.suggestion (season first, beginner). Pins in kv pins_series / pins_books
  (data/hub/Courses.kt `Pins`), pin buttons on playlist page, book page, long press on Home series / path cards.
- Levels: data/hub/Courses.kt (Level, CourseSubject list, levelOf heuristics, Courses.isCourse(ctx) = book or course ≥5).
  Book.level, Book.season, new books RAMADAN_MAJALIS, MANASIK. SeriesScreen (Screen.SeriesPage(level)).
- Home: continue = videos + loose playlists; "continue series" = real courses not in the path; startSeries removed,
  replaced by 3 level tiles. Pull-to-refresh removed.
- Signals (data/hub/Signals.kt): watched (x2 at 80 %), shares, clips at 80 %, likes; pause / reset intervals (kv).
  Used by Taste, Home, Clips, recs. Preferences dialog on history title (MyList).
- Player end: countdown 8 s with thumbnail; cancel / autoplay off → endChoices (next + best rec outside the list,
  Playback.recommendedList). Autoplay switch in controls top right.
- Recs: "contains this video" badge on the thumbnail; "more" cut at 8; "for you" 5 videos + 4 clips blocks.
- Clips: ClipsStart.open(video, ClipOrigin, query); ClipsViewModel.bring/left re-rank with anchor strength
  (search 1.2, home 0.7 decaying at skips, tab 0); Playback.swapQueue; resync to the playing clip on tab return.
- TitleTranslator: failed titles are retried (were dropped).
- Buy dialog: Amazon / Google chips. videoMenu: watch later.
- NEXT idea: page ranges per episode for books (needs page counts per book).


## v65 (published; v64 failed on compile errors)
- Pins = courses: Pins.series() with subject ("book:<BOOK or query>" or subject id). Rules: 1 per subject, 2 books;
  FULL -> message, long press on PinControl -> replace dialog. PinControl + CourseRow in ui/components/Series.kt.
- CourseCheck (kv plcheck:url, measured in NewPipeSource.playlist): real course = >=75 min total and avg >=8 min
  or >=40 parts and >=3 h. EpisodeOrder.fix reverses upside-down playlists (episode numbers in titles).
- Scholars: data/scholar_meta.json (country by index ranges of scholars.json, hidden rank with top tier).
  ScholarRank (chosen kv pref_scholars | watched | rank), ScholarPrefsScreen (Screen.ScholarPrefs). Taste favours them.
- SeriesScreen: per subject 3 checked courses, distinct scholars and books, "see others". Books by T title.
- Search: Videos / Books tags (searchBooks, kv booksearch:). SearchStart.books.
- Player: planned() next/other marks on rec cards, prepareNext (series looked up early), end choices with
  thumbnails + shade, 700 ms debounce, end of playlist countdown to best rec. Queue header "Your queue".
  Rec cards: watch later / play next chips. Scroll to top on new video. Subtitles labelled auto-generated.
- Clips: TextureView layout (res/layout/clip_player_view.xml), seek on re-attach when paused, play sign; 70 %.
- Notification -> Clips tab (ACTION_OPEN_PLAYING); update notification -> Home top.
- Updater: InstallReceiver retries once by itself, reports status to telemetry ("update" kind), no toast on ABORTED.
- Translator: failed titles dropped, retried only by screens still showing them (TitleTranslator.retry).
- Home pull-to-refresh restored. Tooltips (Tip) on header and like/share.
- REMIND the owner (when timing fits): 1) page ranges per episode for books (needs page counts);
  2) prompt for another chat: classify each official playlist (official or not, level by prior knowledge needed,
  dialect e.g. Egyptian vs fusha); 3) lives section (needs live status of videos).

## v67 (published)
- French texts reviewed (values-fr), section names without articles (Hub.kt, Courses.kt); "Clips" everywhere.

## v69 (published)
- Downloads: downloadPlaylist(url) loads the full list then enqueues (skips saved = completes); playlistMenu (long press) on CourseRow, Home series, path cards; banner "download the N missing" on playlist page; Downloads group "complete" (kv plsize:pl:url); DownloadRepository.kick() restarts a dropped job (app start, downloads shown) + telemetry; worker outer error reported and retried.

## v72 (published; v71 failed on imports)
- Big simplification after user tests: tabs Home / ForYou (ui/foryou) / Shorts / Quran (ui/quran, Surahs) / MyList; Scholars tab -> page.
- Home: faces row on top (ScholarFace, ScholarRank), update banner gold (only strong gold), Mes cours (journey only if started/pinned, neutral), event block framed + explained + opens one section, continue, book explanations (hint), full courses by level (hint), WL, subjects, sciences. Removed shorts, subscriptions, fav channels, latest, scholar rows, quran, endless feed.
- Book page: scholar faces grid (CourseCheck.info lessons + avg length), buy in top bar. Playlist page: Start + Follow buttons for courses.
- Scholar page: his book explanations and courses (channel playlists), bio button, latest, channels.
- Onboarding: ScholarPrefsScreen(onboarding) grid of faces, kv onboarded. Shorts swipe hint (kv swipe_hint). ForYou long-press tip. Activity map explained.

## v75 (published)
- AppLocale (core): whole UI in kv app_language (fr/en/ar), MainActivity.attachBaseContext, recreate on change.
- scholarShort() (known short names, clash -> first name). ScholarScreen waits for courses (no flash), icons on all sections, subjectIcon().
- Lives (data/hub/Lives.kt, NewPipeSource.liveNow, 30 top channels, 10 min cache, no 24/7) -> Home "En direct".
- Player: ArrowBack, ActionPills (like/share/listen/later/download) under title, title tap area spaced, no recs in playlists, "Episodes" chip. Rec blocks.
- Headphones: AudioDeviceCallback in PlaybackService resumes (paused <2 h). Skip/episode buttons default on.
- Level colours (Level.color), book cards taller, event "Today" + "x / y watched" (5 videos), whoSays() scholar short names on Home cards.
- Translator Glossary (books, scholars, names) + one-time retranslation (kv tr_glossary).
- Playlist page: Start first time, "Resume (episode N)" after; old continue banner only for non-courses.
- REMIND: logo redesign once the owner picks a name/idea; page ranges per episode; prompt to classify playlists.

## v77 (published)
- Updater: ReentrantLock + shared progress while waiting, size from GitHub asset, install 0.4 s after download; Home bar full during swap.
- Downloads: SignInConfirmNotBotException (YouTube bot check on some networks, seen on a Samsung) -> stays QUEUED, retried later.
- New launcher icon (book under arch). TopicGrid (2 columns, icons) for subjects/sciences. Shorts titles in recs. Level colours muted. Rec blocks surfaceContainerHigh + border. Headphones 24 h. ForYou refresh wheel.

## v79 (published)
- Swipe the video down -> back (GestureDetector onFling in PlayerScreen). Warm colours ui/theme Card/Tile, rec blocks without border. whatsnew files updated in v81.
- NEXT: YouTube bot check alternative (PoToken WebView like NewPipe), see handover.

## v81 (published)
- whatsnew texts updated (swipe down, warm colours). No code change.
- YouTube bot check, checked 2026-12-22: `setPoTokenProvider` DOES NOTHING in NewPipeExtractor v0.27.2 (its Javadoc: no client uses
  poTokens until SABR support); only the VISIONOS client is used. So PoToken = our own WebView BotGuard + own player request, uncertain.
  On the blocked Samsung 5 other clients were refused too (inbox, subtitles) -> the block is by network address.
  Options shown to the owner (waiting for his choice, nothing coded): A) explain + retry on network change + IPv4/IPv6 switch
  (Http.client dns), B) PoToken, C) optional YouTube login.

## Quran page offline (T-013), published 2026-12-22 after v84
## NOT published: branch `claude/essai-lecteur` (on top of coran-hors-ligne) — T-014: video playback trial, fake YouTube
- Build type `essai` (app/src/essai, never in the release: checked by the workflow) + tests/phone/essai_lecteur.py, faux_youtube.py. Workflow `essai-lecteur.yml`, result = its log. Does not test YouTube itself.
- Found: after a long network cut (about 50 s of reserve used up) the video does not restart by itself, "Réessayer" is needed (not fixed). essai.py now fails when nothing was tapped.

## NOT published: branch `claude/coran-hors-ligne` (on top of the v82 branch) — T-013
- Endless wheel on Quran (and For you) when first opened without network: ui/components/CatalogWaiting.kt (message + Retry,
  reloads by itself when the network returns). Phone trial scene `coran-hors-ligne`; the trial now also runs unit tests.

## v84 (published 2026-12-22; called "v82" while in progress)
- Tests + assembleRelease green. Trial on a virtual phone green (workflow essai-telephone, run 3, same commit). YouTube block: the IPv4
  route is not confirmed on a really blocked phone; look for "[diag] youtube refused" in the inbox.
- Content: leaving animation (ui/player/PlayerExit.kt); "Durus" word with U = open book; YouTube bot check: retry through IPv4
  (core/Route.kt, core/Ipv4Connection.kt, Http.Downloader), message + automatic restart on network change (only while the player
  screen is open); new icon chosen by the owner: 4, open book in an eight-pointed star, gold on green; whatsnew texts.
- Final review fixes: resume position kept after a network change / Retry, stale state, unreachable IPv4 (Route.goBack).
- "Pour toi" or "Recommandé"? Advice to give: keep "Pour toi" (shorter, fits). No code.

## Update install loop (T-007, published in 1.0.87)
- Reproduced on virtual phones (Android 11, 14, 16): Cancel, Back or Home on Android's confirm screen left the banner
  on "Installing…" about 90 s (Settings: "100 %" with no end). Closing from recents freed it. Now about 2 s everywhere.
- The confirm screen is started with CLEAR_TASK: after Home, Android brought back the OLD screen, whose Install did nothing
  once its session was abandoned. An install still running after 90 s is left alone (up to 10 min more).
- Trial: `.github/workflows/essai-maj.yml` + `tests/phone/essai_maj.py` (fake release server), report on branch `maj-report`.
- Not checked: a real phone, a brand's own install screen (Xiaomi, Samsung), Play Protect, a slow install.

## Rebuild, step B0 (T-015, branch lot-b0, not merged, not published)
- AGP 8.13.2, compileSdk 36, Media3 1.11.2, Compose BOM 2026.06.01 (last one for compileSdk 36), Room 2.8.5, KSP 2.3.16,
  DataStore 1.2.1, Navigation 3 1.2.2 (Room, DataStore, Navigation: present, not used yet). Module `:testing` (empty for now).
- Errors: `BackgroundErrors.scope()` is the only way to create a scope; `ArchitectureTest` (app tests, instead of detekt) refuses new
  `runCatching` / `catch (e: Exception)` in coroutine code (old ones listed in `swallowed-errors.txt`).
- Outbox = `ReportQueue`: a report is removed only when ntfy's own answer comes back; a refused one stays (20 at most).
- StrictMode: trial builds only (`-Pstrict=true`), log only; `penaltyDeath` at B16, when the old screens are gone.
- Publishing: `release.yml` by hand from main (trial, then family). Rules and scripts checked by `tests/essai_publication.py`.
- Not checked: a real phone, the virtual phones with these versions, release.yml on GitHub itself.

## Virtual phone, runs of 2026-12-24 (T-024, branch lot-tel, not published)
- New player: when YouTube refuses and its official player fails too, the message is the YouTube one (was the raw word
  "EngineBroken"), and it starts again by itself on another network (`NetState.link`).
- Quran: feeds answering 503 are asked once more after 5 s (`secondChance`), and every reciter is shown even without videos yet.
- Trial: closes the "Pixel Launcher isn't responding" window, waits for Android before opening the app, fails when no button was pressed.
- D8 "metadata 2.4.0 / 2.5.0" lines: harmless while `isMinifyEnabled = false`; Kotlin 2.4 needs R8 9.1.29 (AGP 9.1+) before B14.
- Not seen yet: a video really playing in the new player on a phone (YouTube refuses GitHub's servers).

## Trial "garde tout": 1.0.87 -> rebuild loses nothing (T-024, branch lot-maj, not run yet on GitHub)
- `tests/phone/garde_tout.py`, job `garde-tout` of `essai-maj.yml` (Android 11, 14, 16), report `maj-garde-<api>/LISEZ-MOI.txt` on
  branch `maj-report`, with captures and a copy of both databases at each step. release.yml waits for it.
- Real 1.0.87 of the Release, filled in the `durus.db` it made itself, then: update over it, compare the screens and `user.db`,
  reopen twice, two gestures, refused downgrade, 1.0.87 code on the new data, update again.
- Key: on a branch both APKs get the machine's throwaway key (1.0.87 signed again); release.yml uses the two real signatures.
- Durus alone is cut from internet there (iptables), so nothing leaves for ntfy.
- Going back: Android refuses a lower versionCode without uninstalling (= everything lost). Only an old code with a new number works;
  the trial forces it with `install -d`, which only a test phone accepts.
- Phone run of commit 1b995d7: 7 scenes green (player: YouTube refused, so not verified). Seen on the captures and repaired: name of the
  chosen tab unreadable (Material3 now uses `secondary`), version on 4 lines with large text, name cut in the small medallion;
  in the trial: launcher error window over every capture, "landscape" never turned.
- Checked without a phone: the comparison against the real importer (Robolectric), the whole script against a fake adb.

## Nouvelle interface, retours du testeur (T-051, T-052, branche claude/project-thread-412c6y, non publié)
- Sentiers : une leçon finie une fois (`doneAt`) reste finie ; « suivant » (`Playback.mayOpen`) n'ouvre pas une leçon fermée.
- Shorts : avec une leçon dans le lecteur, rien ne démarre sans toucher, et le mini-lecteur reste.
- « Rester » (`stayAt`) : pas de saut vers l'avant d'une leçon commencée (reprise à sa place), ni dans le dernier cinquième d'une neuve.
- Tests `ui2.*` verts (523). Pas rejoué sur téléphone virtuel ni réel.

## NOT published: branch `claude/project-thread-uclwc0` — T-008 (QG T-040), T-009 (QG T-015)
- A long cut no longer stops the video. player/Recovery.kt: a Media3 `LoadErrorHandlingPolicy` tries network errors again every
  1 to 5 s for 30 min at most; the player stays "buffering", so position, pause, wake lock and foreground service are kept.
  Before, the player stopped and Android then killed the service with the screen off (seen in the trial on the old code).
- Opening a video without network waits the same way; the last one chosen wins. Message "No connection. It will start again by itself."
- Wi-Fi to mobile: the old links are refused (403), fresh ones are fetched at the same second; the service stays in the foreground
  (PlaybackService.onUpdateNotification). The 2 automatic reloads per failure are given back after 1 min of good playback.
- Not network (server says no, bad video): same limits as before, no loop. After 30 min: "Retry". Bot-check restart unchanged.
- Trial essai_lecteur.py: long cut (screen on, screen off + 60 s), Wi-Fi to mobile, paused during the cut, opened offline, server refusing.
- Trial essai.py checks the language: at least 3 texts of the wanted language (read from strings.xml), none of another; with a control scene.
- NOT checked: a real phone (Samsung/Xiaomi battery saving, deep sleep), real YouTube links after a change of network, the 30 min limit
  in real time (unit test only), live streams, next lesson of a playlist opened during a cut with the screen off.
## Lists from BatchShuyukh copied (branch claude/project-thread-ue0sds, not on main)
- 345 channels (+24, -13), 159 scholars (+6, -63), whitelist version 3. Re-copy + check: `python3 -I tools/sync_savants.py <BatchShuyukh>/output`.
- Only output/whitelist.json (100 %); 95-99 and filtered lists stay out (app ignores hidden_videos). Bios still not copied.
- The app downloads data/whitelist.json from main: the new channel list reaches phones only once merged into main.
## NOT published: branch `claude/project-thread-45k2r6` (on top of project-thread-uclwc0) — T-012 to T-016
- Ready since 2026-12-23 23:05 UTC: every trial green (screens on Android 14 and 11, playback, unit tests). Waits for the owner's yes (QG durus--D-026).
- Asked by the owner on 2026-12-23 (six requests). One single version with the video repair (T-008, T-009).
- T-012 small window: player/Pip.kt (picture-in-picture). Android 12+: auto-enter; before: onUserLeaveHint. Only while a picture
  plays on the Player or Shorts page. Closed with its cross = paused. Setting `smallWindow`, on by default.
- T-013 Shorts: cause = back after 10 min, the list was sorted again and the pager animated down to the clip's new place (~100).
  Rules in ui/clips/ClipFollow.kt: the clip on screen never moves; slide only to the next page, jump otherwise; the page opens
  directly on the right clip; no auto-next while the app is not on screen.
- T-014 Quran: search (reciters, surahs, group channels). "Coran et récitations" is a group, not a person: no "Cheikh" before it.
- T-015 full lists with search: ui/mylist/LibraryScreen.kt (history, continue, series, liked, watch later, playlists).
- T-016 levels: ui/components/LevelPicker.kt on Home (books, courses), scholar page, series page. Choice kept (kv `level_*`).
- Tests: ClipFollowTest, PipTest, ListSearchTest; tests/phone/essai_ecrans.py (workflow essai-ecrans, trial app filled through its
  database, plus a control job: the old version must fail the Shorts scene).
- Maven Central answers 429 in the sandbox: use Google's mirror through an init script (never in the repository).
- First tester (2026-12-23), fixed: surah kept while a reciter is searched; "2" or "al" no longer lists every reciter; first letter finds
  surahs; a line removed far down a list goes away; a search in French also translates the titles never shown; "Share" does not open
  the small window (Android 8-11); offline is not "no course"; level names with big text; white names on the subject tiles (light theme).
- Second tester, fixed: the chosen surah is freed once it plays; the small window also opens while the video loads (slow network, next lesson).
- Third tester, fixed: a pause made while the video loads is known at once (`Playback.going`), so no paused small window; a surah being
  looked for is cancelled by the cross, Back or another surah (read in the code, no automatic test: needs the real network).
- Proof for T-013: the control job films the old version (it scrolls by itself, clips 10, 25, 13, 10); the new one stays on its clip.
- To try only some screens: `[essai: fenetre, niveaux+coran]` in the commit message.

## Open questions (to confirm with the owner)
- How to measure "scholar level" and "native Arabic".
- Who reviews religious texts and translations before publishing; an Arabic speaker for the Arabic UI texts.
- Rule on music in videos already accepted; date and content of the public version.
- Redesign on another branch may change `docs/DESIGN.md` rules. Is 48 dp the minimum button size for this project?
- `allowBackup="true"` (history may go to the Google backup): wanted? Warn users that free text in a report becomes public?
- Is there a backup copy of the signing password outside GitHub?

## Publication de la version prête (28/12, son oui : carte « Oui aux 3 »)
- Branche claude/project-thread-jcpth9 = 45k2r6 + main. data/scholars.json, scholar_meta.json et whitelist.json = ceux de main (D-025 = Non).
- essai_savants.py vise la nouvelle liste (non publiée) : ses échecs sur les noms retirés sont attendus ici.

## Fusion de main (c7046eb) dans la refonte (T-051, branche wt/merge, non publié)
- Portés dans player2 : petite fenêtre (réglage, Shorts, pendant le chargement), message « Pas de connexion », Shorts
  qui n'avancent pas app cachée, faux YouTube du build `essai`. Anciens lecteur, Pip et Recovery retirés.
- Différence voulue par la refonte (ARCHITECTURE.md §3) : après 30 min de coupure, on attend encore (main : « Réessayer »).
- Tâches de main renumérotées T-053 à T-061 (numéros déjà pris ici).
- Pas rejoué sur téléphone virtuel ni réel. essai_lecteur.py écrit pour l'ancien lecteur.

## T-062 : essai de lecture avec le nouveau lecteur (28/12)
- Causes trouvées : adresse vide du manifeste (Media3 1.11 la prend pour un fichier du téléphone : 1 s d'avance) ; lecteur vidé à la
  coupure (écran verrouillé sans leçon) ; lien ouvert sans réseau abandonné ; script qui nommait l'ancien service.
- Réparé, avec des tests. Le lecteur garde la leçon 30 min pendant une coupure. Confirmé par l'essai CI `essai-lecteur` (16 étapes, b33eb0c).

## Essais virtuels du 28/12 (PR 16, à ne pas fusionner)
- Réussis : nouvelle interface, lecteur, écrans, mise à jour depuis 1.0.87 et 1.0.109 (Android 11, 14, 16). La panne du 24/12
  (essai-maj, Android 14 depuis 1.0.87) ne s'est pas reproduite ; sa cause reste inconnue.
- Fragiles : Maven Central répond parfois 429 à la compilation ; le témoin des Shorts dépend d'un ancien défaut qui n'apparaît pas toujours.
- Jamais essayé sur un vrai téléphone.

## T-063 : « Durus essai », la nouvelle interface à côté de l'app (28/12, branche wt/apercu, non publié)
- Type de build `apercu` (`com.durus.app.apercu`, `app/src/apercu`) : aucune mise à jour, aucun signalement envoyé, pas de sauvegarde
  Android, pas d'ouverture des liens YouTube (le partage reste), dossier `Download/Durus essai`, ouvre la nouvelle interface.
- Catalogue : aucune branche `catalog` publiée ; il est fabriqué ici et mis dans l'APK (333 chaînes, 321 657 vidéos, sans classement des images).
- Refaire : `scripts/apercu.sh <dossier privé de la clé> <dossier de travail>`. Clé jetable et APK : dossier des fichiers du projet, `durus/apercu/`.
- Pas essayé sur un téléphone (ni virtuel) ; installation du catalogue essayée en test JVM (25 s).

## T-064 : la journée complète (29/12, branche claude/project-thread-412c6y, non publié)
- Nouvelle interface, « Aujourd'hui » : 15 min (ou la leçon) du sentier + les cartes = journée complète, le reste libre. Choix : `docs/refonte/DEMANDES-8.md`.
  Tests JVM seulement : ni téléphone ni émulateur.

## T-066 : Coran sans lire, et ses retours sur « Durus essai » (29/12, branche claude/project-thread-412c6y, non publié)
- Coran : grille des 114, un appui, « Continuer l'écoute », la sourate suivante toute seule. Retours : fin de leçon, Shorts, « 15 min sur 1 h 33 ».
  Choix, limites et questions : `docs/refonte/DEMANDES-9.md`. `Surahs.whole` et `Recitations.find` servent aussi l'ancienne interface.
  Tests JVM seulement : ni téléphone ni émulateur ; la scène 9b de `tests/phone/nouvelle.py` n'a pas tourné.

## Mesure (28/12, branch claude/project-thread-ct1f9u, not on main)
- `mesure/`: script measure copied from qg (workflow mesure.yml, read-only) + `durus.json`, `distance.py`, `liste.sha256`.
- A yes to change whitelist/scholar files also updates `mesure/liste.sha256` (`sha256sum data/whitelist.json data/scholars.json data/scholar_meta.json`).
- Merge to main only with their yes, and with [skip ci] (a plain push on main publishes).

## Publication : refusée pour l'instant (29/12 17 h 18, T-066)
- Sa réponse à `decisions/durus--D-publier-2912` : « J'attends le nouveau visuel ». Rien de publié, PR 16 non fusionnée. Le Coran amélioré (c78ceba) est gardé prêt et partira avec le nouveau visuel ; il faudra une nouvelle question sur la version exacte.
- Sur c78ceba : essais téléphone (lancés à la main), écrans, lecteur réussis ; mise à jour réussie sur b38a3b9 (même application). `essai_savants` : échecs attendus sur la liste en ligne.
- Non expliqué : un plantage natif de la scène `petit-ecran` sur b38a3b9. Rejoué 36 fois (c78ceba) et 36 fois (sources c7046eb, la famille) le 29/12 : 0 plantage (PR 22, branche claude/project-thread-2310mj). Depuis c78ceba le journal entier est gardé (`plantage.log`).

## Fonds « pays musulmans » (style 2)
- Version 12 (31/12) : `docs/refonte/pays12/` (maquette seule, PR 25, rien dans l’application) : sable, pétales teintés par l’heure et la pluie, reflet du lac, fleurs seules, nuages peints. Attend son avis. Jamais essayée sur un téléphone.
- Version 13 (01/01) : `docs/refonte/pays13/` (maquette seule, PR 25, rien dans l’application) : vent naturel, fleurs entières seules, pétales qui tombent, sable, fonds et pots redessinés derrière les plantes. Attend son avis. Jamais essayée sur un téléphone.
- Version 14 (01/01) : `docs/refonte/pays14/` (maquette seule, PR 25) : découpes refaites et contrôlées (`controle.py`), pots, pétales, sable. Attend son avis. Jamais essayée sur un téléphone.
- Version 15 (01/01) : `docs/refonte/pays15/` (maquette seule, PR 25) : tronc réparé automatiquement, rafale commune, reflets, ombres, étoile filante. Attend son avis. Jamais essayée sur un téléphone.
- Version 16 (01/01) : `docs/refonte/pays16/` (maquette seule, PR 25) : vent de sable redessiné dans le style, toucher le paysage lance un souffle. Attend son avis. Jamais essayée sur un téléphone.
- Version 17 (01/01) : `docs/refonte/pays17/` (maquette seule, PR 25) : poussière plus détaillée, étoiles au toucher, glisser pour faire avancer la journée. Attend son avis. Jamais essayée sur un téléphone.
- Version 18 (01/01) : `docs/refonte/pays18/` (maquette seule, PR 25) : étoiles et soleil au doigt retirés, poussière discrète, versets en touchant le paysage (association à valider par lui), sons, mode écoute. Attend son avis. Jamais essayée sur un téléphone.
