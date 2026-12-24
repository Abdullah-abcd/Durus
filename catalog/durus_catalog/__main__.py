"""python -m durus_catalog pull|collect|build|sign|publish|push  (see catalog/README.md)"""
import argparse
import json
import random
import shutil
import sys
import time
from pathlib import Path

from . import adapters, publish
from .build import build, engine_file
from .collect import Clock, Collector
from .state import State
from .validate import CannotCheck, Refused, validate

ROOT = Path(__file__).resolve().parents[2]


def _inputs(a):
    rules = json.loads(Path(a.rules).read_text(encoding="utf-8"))
    if a.min_channels is not None:
        rules["min_channels"] = a.min_channels
    everyone = adapters.channels(a.data, {**rules, "scholar_levels_shown": None})
    people, details, ids = adapters.scholars(a.data, a.scholars, everyone)
    channels = everyone
    if rules.get("scholar_levels_shown") is not None:
        levels = {}
        for p in people:
            for c in p.get("channels", []):
                levels.setdefault(c, set()).add(p.get("level"))
        if not any(p.get("level") for p in people):
            sys.exit("scholar_levels_shown is set but the scholars file has no level: nothing done")
        channels = adapters.channels(a.data, rules, levels)
    if a.only:
        wanted = set(Path(a.only).read_text().split())
        channels = [c for c in channels if c["channel_id"] in wanted]
    return rules, channels, people, details, ids


def main():
    p = argparse.ArgumentParser(prog="durus_catalog")
    p.add_argument("command", choices=["pull", "collect", "build", "sign", "publish", "push", "sample"])
    p.add_argument("--state", default="_state")
    p.add_argument("--staging", default="_staging")
    p.add_argument("--published", default="_published")
    p.add_argument("--data", default=str(ROOT / "data"))
    p.add_argument("--scholars", help="folder scholars/app of BatchShuyukh")
    p.add_argument("--compilations", default=str(ROOT / "catalog/sources/compilations-app.json"))
    p.add_argument("--rules", default=str(ROOT / "catalog/rules.json"))
    p.add_argument("--keystore", default=str(ROOT / "app/durus.jks"))
    p.add_argument("--minutes", type=float, default=240)
    p.add_argument("--images", type=int, default=20000)
    p.add_argument("--core", default=str(ROOT / "core/build/install/core/bin/core"), help="program of :core: reads the titles and judges the catalogue")
    p.add_argument("--certificate", default="_durus.pem", help="public certificate: written by sign, read by publish")
    p.add_argument("--drop-to", type=int, help="build, sign, publish: a big drop is wanted, this many channels are left")
    p.add_argument("--drop-reason", help="build: why, written in the manifest")
    p.add_argument("--branch", help="pull, push: name of the branch")
    p.add_argument("--folder", help="pull, push: its content")
    p.add_argument("--today", help="YYYY-MM-DD, to rehearse another day")
    p.add_argument("--only", help="file with the channel ids of a trial")
    p.add_argument("--min-channels", type=int)
    a = p.parse_args()
    live = Path(a.published) / "manifest.json"

    def accept(certificate=None):
        print(validate(a.staging, a.core, a.rules, live if live.exists() else None, a.drop_to, certificate, a.min_channels))
    try:
        _run(a, accept)
    except Refused as e:
        print(f"{e}\nNothing is published, the last good version stays.")
        if "  drop: " in str(e) or "  too_few: " in str(e):
            print("If this drop is wanted: start again by hand with drop_to = the number of channels left, and the reason.")
        sys.exit(1)
    except CannotCheck as e:
        print(f"The validator of :core did not answer, nothing is published. {e}")
        sys.exit(2)


def _run(a, accept):
    if a.command == "sign":
        publish.sign(a.staging, a.published, a.keystore, accept, a.certificate)
        return print("signed and checked")
    if a.command == "publish":
        return print("published, new files:", publish.publish(a.staging, a.published, accept, a.certificate))
    if a.command in ("pull", "push"):
        if not a.branch or not a.folder or a.branch == "main":
            sys.exit("--branch and --folder are needed")
        note = Path(a.folder).resolve().with_name(Path(a.folder).name + ".commit")      # beside the folder, so never published
        if a.command == "pull":
            seen = publish.pull(ROOT, a.branch, a.folder)
        else:
            seen = publish.push(ROOT, a.branch, a.folder, note.read_text().strip(), f"{a.branch} {Clock(a.today).date():%Y-%m-%d} [skip ci]")
        note.write_text(seen or "")
        return print(a.command, a.branch, seen or "(does not exist yet)")
    rules, channels, people, details, ids = _inputs(a)
    if a.command == "sample":            # 40 channels of every size and kind, always the same
        pool = sorted(channels, key=lambda c: (bool(c.get("category")), c.get("video_count") or 0))
        step = len(pool) / 40
        chosen = [random.Random(i).choice(pool[int(i * step):int((i + 1) * step)]) for i in range(40)]
        return print("\n".join(c["channel_id"] for c in chosen))
    clock, state, started = Clock(a.today), State(a.state), time.monotonic()
    compilations, used = adapters.compilations(a.compilations)
    if a.command == "collect":
        collector = Collector(state, channels, clock, a.minutes, a.images)
        report = collector.run()
        collector.extras(used)
        report["seconds"] = round(time.monotonic() - started, 1)
        print(json.dumps(report, ensure_ascii=False, indent=1))
        if not report["healthy"]:
            print("REFUSED: less than half of the channels answered, nothing is published")
            sys.exit(3)
        return None
    previous = publish.current(a.published)
    if a.drop_to is not None and not (previous and (a.drop_reason or "").strip()):
        sys.exit("--drop-to needs --drop-reason and a catalogue already published")
    shutil.rmtree(a.staging, ignore_errors=True)
    manifest, notes = build(state, channels, people, details, ids, compilations, a.staging, clock, rules, previous, engine_file(a.data), a.core, a.drop_to, (a.drop_reason or "").strip())
    print("\n".join(notes))
    accept()
    if a.drop_to is not None:
        print("announced drop:", " ".join(f"{k} {previous['counts'][k]} -> {manifest['counts'][k]}" for k in ("channels", "videos", "scholars")))
    state.save()
    print("valid", json.dumps({"version": manifest["version"], **manifest["counts"], "seconds": round(time.monotonic() - started, 1)}))


if __name__ == "__main__":
    main()
