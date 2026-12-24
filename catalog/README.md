# Durus catalogue

Reads the channels of `data/whitelist.json` on YouTube every night and publishes one signed set of files that the app downloads.

## By hand

    pip install -r catalog/requirements.txt
    gradle :core:installDist
    cd catalog
    python -m durus_catalog collect --state ../_work/state          # YOUTUBE_API_KEY; without it: RSS and yt-dlp
    python -m durus_catalog build --state ../_work/state --staging ../_work/staging --published ../_work/published \
        --core ../core/build/install/core/bin/core
    python -m durus_catalog sample --help                           # labelled thumbnails, precision of the picture class
    CORE=core/build/install/core/bin/core python -m unittest discover -s tests    # no network

## On GitHub (`.github/workflows/catalog.yml`)

| | |
|---|---|
| Secrets | `YOUTUBE_API_KEY` (YouTube Data API v3 only), `DURUS_KEY_PASSWORD` (already used for the APK) |
| Branch `catalog-state` | what was collected, kept even when the day is refused |
| Branch `catalog` | one commit without parent, replaced in one push; the last 7 manifests |

- The workflow starts by hand only, and publishes only when `publish` is ticked. GitHub shows it once the file is on the default branch.
- To run it every night, uncomment the `schedule` lines.

## Good to know

- Quota: 9 500 units a day at most. Filling takes 2 or 3 days; afterwards a day stays under 500 (new videos, then the oldest lists again).
- A channel that closes, or loses more than 20 % of its videos, is believed after 3 days and named in `removed` for 30 days.
  When more than 5 % of the channels do so at once, it is taken for a fault: closed channels stay as they were, and a big drop publishes nothing.
- `catalog/rules.json`: `min_channels`, `max_drop`, `channel_deny`, `welcome`, `scholar_levels_shown`.
- `books.json` and `subjects.json` follow `:core`: run `tools/sync_books.py` after a change there.
- A subject, book or level that is not known stays empty. Nothing is guessed.
