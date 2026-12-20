# Durus

A personal Android app to follow lessons from a chosen list of scholars' YouTube channels:
no ads, background audio, "Continue watching" that keeps you inside the playlist, and
automatic updates.

## How it works

- **Channels**: `data/whitelist.json`. The app downloads this file from the repo, so adding a
  channel here is enough (no app update needed). Non-official channels created on or after
  2022-11-30 are ignored.
- **YouTube engine**: [NewPipe Extractor](https://github.com/TeamNewPipe/NewPipeExtractor).
  A GitHub workflow checks every 6 hours for a new version and, if there is one, builds and
  publishes a new APK automatically.
- **Updates**: the app checks the latest GitHub release and offers a one-tap install.
- **Your data** (progress, history) stays on the phone.

## Building

GitHub Actions builds every push to `main` and publishes `durus-1.0.<n>.apk` as a release.
The latest build report is on the `ci-report` branch.

## License

GPL-3.0, like NewPipe and NewPipe Extractor, whose code this project uses
(`YoutubeHttpDataSource` is adapted from NewPipe).
