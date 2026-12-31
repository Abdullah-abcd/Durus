# Durus catalogue

Reads the channels of `data/whitelist.json` on YouTube every night and publishes one signed set of files that the app downloads.

## By hand

    pip install -r catalog/requirements.txt
    gradle :core:installDist
    cd catalog
    python -m durus_catalog collect --state ../_work/state          # YOUTUBE_API_KEY; without it: RSS and yt-dlp
    python -m durus_catalog build --state ../_work/state --staging ../_work/staging --published ../_work/published
    python -m durus_catalog sample --help                           # labelled thumbnails, precision of the picture class
    python -m unittest discover -s catalog/tests                    # from the root of the project; no network, 2 to 4 minutes

## On GitHub (`.github/workflows/catalog.yml`)

| | |
|---|---|
| Secrets | `YOUTUBE_API_KEY` (YouTube Data API v3 only), `DURUS_KEY_PASSWORD` (already used for the APK) |
| Branch `catalog-state` | what was collected, kept even when the day is refused |
| Branch `catalog` | one commit without parent, replaced in one push; the last 7 manifests |

- The workflow starts by hand only, and publishes only when `publish` is ticked. GitHub shows it once the file is on the default branch.
- To run it every night, uncomment the `schedule` lines.

## A big drop that is wanted

`CatalogValidator` of `:core` is the only judge: `build`, `sign` and `publish` ask it, and stop unless it says yes.
More than 10 % of the videos or scholars, or 20 % of the channels, in less than the day before: refused. If it is wanted (scholars filtered, channels deleted):

1. Run the workflow without `publish`. It is refused and says `channels: 334 → 180`.
2. Run it again with `drop_to` = `180` and `drop_reason`. The number must be exact.

The manifest then carries `drop` (figures and reason, signed). Phones accept it, even under 200 channels, never under 20.
Every manifest also carries `before`, the figures of the version just before: a phone that was off for months compares with them, not with its old catalogue.
A channel that is kept still may not lose more than 20 % of its videos without being named in `removed`.

## Good to know

- Quota: 9 500 units a day at most. Filling takes 2 or 3 days; afterwards a day stays under 500 (new videos, then the oldest lists again).
- A channel that closes, or loses more than 20 % of its videos, is believed after 3 days and named in `removed` for 30 days.
  When more than 5 % of the channels do so at once, it is taken for a fault: closed channels stay as they were, and a big drop publishes nothing (announce it if it is true).
- `catalog/rules.json`: `min_channels`, `max_drop`, `channel_deny`, `welcome`, `scholar_levels_shown`.
- `books.json` and `subjects.json` follow `:core`: run `tools/sync_books.py` after a change there.
- A subject, book or level that is not known stays empty. Nothing is guessed.
