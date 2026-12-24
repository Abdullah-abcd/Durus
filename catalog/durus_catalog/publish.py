"""Signs a validated staging folder, puts it in the published folder, and sends that folder to its branch in one push.

A branch is rewritten as one commit without a parent: phones see the old catalogue or the new one, never a mix."""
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


def signed(folder, certificate_file):
    """True if manifest.sig of the folder is right. Without it, someone could shrink the live manifest to hide a drop."""
    folder = Path(folder)
    with tempfile.TemporaryDirectory() as t:
        public, raw = Path(t) / "public.pem", Path(t) / "sig"
        public.write_bytes(_openssl("x509", "-pubkey", "-noout", "-in", str(certificate_file)))
        try:
            raw.write_bytes(base64.b64decode((folder / "manifest.sig").read_bytes()))
            _openssl("dgst", "-sha256", "-verify", str(public), "-signature", str(raw), str(folder / "manifest.json"))
        except (OSError, ValueError, RuntimeError):
            return False
    return True


def sign(staging, published, keystore, accept, certificate_file, password_variable="DURUS_KEY_PASSWORD"):
    """manifest.sig = SHA256withRSA of manifest.json, base64, with the key that signs the app.
    accept(certificate): the validator of :core, asked before (None) and after with the public certificate. It raises to refuse."""
    (Path(staging) / "manifest.sig").unlink(missing_ok=True)
    accept(None)
    if not os.environ.get(password_variable):
        raise RuntimeError(f"secret {password_variable} missing: nothing is published")
    manifest = Path(staging) / "manifest.json"
    with tempfile.TemporaryDirectory() as folder:
        key, raw = Path(folder) / "key.pem", Path(folder) / "sig"
        key.touch(0o600)
        key.write_bytes(_openssl("pkcs12", "-in", str(keystore), "-nocerts", "-nodes", "-passin", "env:" + password_variable))
        raw.write_bytes(_openssl("dgst", "-sha256", "-sign", str(key), str(manifest)))
        certificate = _openssl("pkcs12", "-in", str(keystore), "-clcerts", "-nokeys", "-passin", "env:" + password_variable)
        write(certificate_file, _openssl("x509", data=certificate))           # public part only
        if current(published) and not signed(published, certificate_file):
            raise RuntimeError("the live manifest was not signed with this key: nothing is signed")
        write(Path(staging) / "manifest.sig", base64.b64encode(raw.read_bytes()) + b"\n")
    accept(certificate_file)


def _paths(manifest):
    for entry in manifest["files"].values():
        if "path" in entry:
            yield entry["path"]
        else:
            yield from (e["path"] for e in entry.values())


def current(published):
    path = Path(published) / "manifest.json"
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else None


def publish(staging, published, accept, certificate_file):
    """Adds the new files, keeps the last 7 manifests and what they name, deletes the rest. Asks the validator one last time."""
    if not Path(certificate_file).exists():
        raise RuntimeError("not signed: nothing is published")
    accept(certificate_file)
    staging, published = Path(staging), Path(published)
    manifest = json.loads((staging / "manifest.json").read_text(encoding="utf-8"))
    fresh = 0
    for path in _paths(manifest):
        if not (published / path).exists():
            write(published / path, (staging / path).read_bytes())
            fresh += 1
    history = published / "manifests"
    for name in ("manifest.sig", "manifest.json"):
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


# ---- branches ----
def _git(repo, *args, env=None, data=None, codes=(0,)):
    done = subprocess.run(["git", "-C", str(repo), *args], input=data, capture_output=True, env={**os.environ, **(env or {})})
    if done.returncode not in codes:
        raise RuntimeError(f"git {args[0]} failed: " + done.stderr.decode(errors="replace")[:300])
    return done


def pull(repo, branch, folder, remote="origin"):
    """Copies a branch into `folder`. Returns its commit, or None when the branch does not exist yet.
    A network failure raises: without the previous manifest, the comparison with yesterday would be skipped in silence."""
    folder = Path(folder)
    found = _git(repo, "ls-remote", "--exit-code", remote, f"refs/heads/{branch}", codes=(0, 2))
    shutil.rmtree(folder, ignore_errors=True)
    folder.mkdir(parents=True)
    if found.returncode == 2:
        return None
    _git(repo, "fetch", "--depth=1", "--no-tags", remote, f"refs/heads/{branch}")
    commit = _git(repo, "rev-parse", "FETCH_HEAD").stdout.decode().strip()
    with tempfile.TemporaryDirectory() as t:
        env = {"GIT_INDEX_FILE": str(Path(t) / "index")}
        _git(repo, "read-tree", commit, env=env)
        _git(repo, "checkout-index", "-a", f"--prefix={folder.resolve()}/", env=env)
    return commit


def push(repo, branch, folder, seen, message, remote="origin"):
    """Replaces the branch by the content of `folder`. `seen`: what pull() returned; refused if someone else wrote since."""
    folder = Path(folder).resolve()
    with tempfile.TemporaryDirectory() as t:
        env = {"GIT_INDEX_FILE": str(Path(t) / "index"), "GIT_WORK_TREE": str(folder), "GIT_DIR": _git(repo, "rev-parse", "--absolute-git-dir").stdout.decode().strip()}
        _git(folder, "add", "-A", "-f", ".", env=env)
        tree = _git(folder, "write-tree", env=env).stdout.decode().strip()
    who = {f"GIT_{x}_{y}": z for x in ("AUTHOR", "COMMITTER") for y, z in (("NAME", "durus-bot"), ("EMAIL", "durus-bot@users.noreply.github.com"))}
    commit = _git(repo, "commit-tree", tree, "-m", message, env=who).stdout.decode().strip()
    _git(repo, "push", f"--force-with-lease=refs/heads/{branch}:{seen or ''}", remote, f"{commit}:refs/heads/{branch}")
    return commit
