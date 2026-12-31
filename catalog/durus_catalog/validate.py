"""The only judge of a catalogue is CatalogValidator of :core, the same code as on the phone. Here: how the server asks it."""
import subprocess
from pathlib import Path


class Refused(Exception):
    """The catalogue is bad (exit code 1). The message is what the validator said."""


class CannotCheck(Exception):
    """No answer: wrong command, or no program. Never taken for a yes."""


def validate(folder, core, rules_file, previous=None, drop_to=None, certificate=None, min_channels=None):
    """Returns what the validator said when it accepts, raises otherwise. `previous`: path of the live manifest, if any.
    Without `certificate` the signature is not checked."""
    line = [str(Path(core).resolve()), "validate", str(folder), "--rules", str(rules_file)]
    for option, value in (("--previous", previous), ("--drop-to", drop_to), ("--cert", certificate), ("--min-channels", min_channels)):
        if value is not None:
            line += [option, str(value)]
    try:
        done = subprocess.run(line, capture_output=True, stdin=subprocess.DEVNULL)
    except OSError as e:
        raise CannotCheck(f"{core}: {e}") from None
    said = done.stdout.decode("utf-8", "replace").strip()
    if done.returncode == 1 and said.startswith("REFUSED"):
        raise Refused(said)
    if done.returncode or not said.startswith("OK version") or certificate and "signature: valid" not in said:
        raise CannotCheck(f"exit code {done.returncode}: {(said + done.stderr.decode('utf-8', 'replace'))[-500:]}")
    return said
