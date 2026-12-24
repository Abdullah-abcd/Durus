"""Signs a validated staging folder, then puts it in the published folder. The manifest is written last."""
import base64
import json
import os
import shutil
import subprocess
import tempfile
from pathlib import Path

from .state import write

KEEP_MANIFESTS = 7


def _openssl(*args, data=None):
    done = subprocess.run(["openssl", *args], input=data, capture_output=True)
    if done.returncode:
        raise RuntimeError("openssl failed: " + done.stderr.decode(errors="replace")[:200])
    return done.stdout


def sign(staging, keystore, password_variable="DURUS_KEY_PASSWORD"):
    """manifest.sig = SHA256withRSA of manifest.json, base64, with the key that signs the app. Checked before returning."""
    if not os.environ.get(password_variable):
        raise RuntimeError(f"secret {password_variable} missing: nothing is published")
    manifest = Path(staging) / "manifest.json"
    with tempfile.TemporaryDirectory() as folder:
        key, public, raw = (Path(folder) / n for n in ("key.pem", "public.pem", "sig"))
        key.touch(0o600)
        key.write_bytes(_openssl("pkcs12", "-in", str(keystore), "-nocerts", "-nodes", "-passin", "env:" + password_variable))
        raw.write_bytes(_openssl("dgst", "-sha256", "-sign", str(key), str(manifest)))
        certificate = _openssl("pkcs12", "-in", str(keystore), "-clcerts", "-nokeys", "-passin", "env:" + password_variable)
        public.write_bytes(_openssl("x509", "-pubkey", "-noout", data=certificate))
        _openssl("dgst", "-sha256", "-verify", str(public), "-signature", str(raw), str(manifest))
        write(Path(staging) / "manifest.sig", base64.b64encode(raw.read_bytes()) + b"\n")


def _paths(manifest):
    for entry in manifest["files"].values():
        if "path" in entry:
            yield entry["path"]
        else:
            yield from (e["path"] for e in entry.values())


def current(published):
    path = Path(published) / "manifest.json"
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else None


def publish(staging, published):
    """Adds the new files, keeps the last 7 manifests and what they name, deletes the rest."""
    staging, published = Path(staging), Path(published)
    manifest = json.loads((staging / "manifest.json").read_text(encoding="utf-8"))
    fresh = 0
    for path in _paths(manifest):
        if not (published / path).exists():
            write(published / path, (staging / path).read_bytes())
            fresh += 1
    history = published / "manifests"
    for name in ("manifest.sig", "manifest.json"):
        if (staging / name).exists():
            data = (staging / name).read_bytes()
            write(history / f"{manifest['version']}{Path(name).suffix}", data)
            write(published / name, data)
    old = sorted(history.glob("*.json"), reverse=True)
    for path in old[KEEP_MANIFESTS:]:
        path.unlink()
        path.with_suffix(".sig").unlink(missing_ok=True)
    named = {p for path in old[:KEEP_MANIFESTS] for p in _paths(json.loads(path.read_text(encoding="utf-8")))}
    for path in published.rglob("*.json.gz"):
        if path.relative_to(published).as_posix() not in named:
            path.unlink()
    shutil.rmtree(staging)
    return fresh
