"""What the job remembers from one day to the next (branch catalog-state). Written after each channel, so a cut loses nothing."""
import gzip
import json
import os
from pathlib import Path


def dump(value):
    return json.dumps(value, ensure_ascii=False, separators=(",", ":")).encode("utf-8")


def pack(value):
    """Same content, same bytes: the file name (its fingerprint) changes only when the content does."""
    return gzip.compress(dump(value), 9, mtime=0)


def write(path, data):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_name(path.name + ".tmp")
    temporary.write_bytes(data)
    os.replace(temporary, path)


class State:
    def __init__(self, folder):
        self.folder = Path(folder)
        self.meta = self._load("meta.json", {})
        self.extra = self._load("extra.json", {})      # videos of compilations outside the white list

    def _load(self, name, default):
        path = self.folder / name
        return json.loads(path.read_text(encoding="utf-8")) if path.exists() else default

    def save(self):
        write(self.folder / "meta.json", dump(self.meta))
        write(self.folder / "extra.json", dump(self.extra))

    def _path(self, channel):
        return self.folder / "ch" / f"{channel}.json.gz"

    def channel(self, channel):
        path = self._path(channel)
        if path.exists():
            return json.loads(gzip.decompress(path.read_bytes()))
        return {"channel": channel, "videos": []}

    def save_channel(self, record):
        write(self._path(record["channel"]), pack(record))

    def forget_except(self, channels):
        for path in (self.folder / "ch").glob("*.json.gz"):
            if path.name[:-8] not in channels:
                path.unlink()
