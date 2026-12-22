#!/usr/bin/env python3
"""Test : python3 .claude/hooks/test_tokens.py"""
import json, os, subprocess, sys, tempfile, uuid
HOOK = os.path.join(os.path.dirname(os.path.abspath(__file__)), "tokens.py")

def lance(taille, ev, avant=()):
    with tempfile.NamedTemporaryFile("w", suffix=".jsonl", delete=False) as f:
        for l in [{"message": {"usage": {"input_tokens": taille}}}, *avant]: f.write(json.dumps(l) + "\n")
    r = subprocess.run([sys.executable, HOOK], input=json.dumps({**ev, "transcript_path": f.name}), capture_output=True, text=True, encoding="utf-8")
    os.remove(f.name)
    assert r.returncode == 0 and not r.stderr, r.stderr
    return r.stdout

for nom in ("UserPromptSubmit", "PostToolUse"):
    ev = {"hook_event_name": nom, "session_id": "test-" + uuid.uuid4().hex, "tool_response": "ok"}
    assert lance(150_000, ev) == ""                                   # rien sous le seuil
    assert lance(250_000, ev) == ""
    s = lance(300_000, ev)
    assert "état du projet" in s and "systemMessage" not in s         # silencieux pour Abdullah
    assert "Colle" not in s
    assert lance(320_000, ev) == ""                                   # une seule fois
    assert lance(320_000, ev, [{"subtype": "compact_boundary"}]) == "" # apres le resume
    assert lance(300_000, ev) != ""                                   # nouveau cycle
    assert lance(50_000, ev) == ""                                    # nettoie
    assert lance(300_000, {**ev, "agent_id": "a1"}) == ""             # pas les agents
gros = lance(10_000, {"hook_event_name": "PostToolUse", "session_id": "g", "tool_response": "x" * 40_000, "tool_name": "Bash"})
assert "Gros résultat" in gros
print("OK")
