#!/usr/bin/env python3
"""Gardien des tokens. Fait sauver l'etat avant le resume automatique, signale les gros resultats, bloque les lectures geantes."""
import json, os, sys, tempfile
for f in (sys.stdin, sys.stdout, sys.stderr): f.reconfigure(encoding="utf-8")
SAUVE = 280_000                       # le resume automatique vient vers 350K a 385K
GROS = 8_000                          # tokens estimes pour un seul resultat
MAX_LECTURE = 60_000                  # octets, sans offset ni limit

def mesure(path):
    """Taille du contexte a la derniere reponse."""
    try:
        with open(path, "rb") as f:
            f.seek(0, 2); f.seek(max(0, f.tell() - 3_000_000)); lignes = f.read().splitlines()
    except (OSError, TypeError):
        return None
    for l in reversed(lignes):
        try: d = json.loads(l)
        except ValueError: continue
        if not isinstance(d, dict) or d.get("isSidechain"): continue
        if d.get("subtype") == "compact_boundary": return None
        m = d.get("message"); u = m.get("usage") if isinstance(m, dict) else None
        if not u: continue
        return sum(u.get(k) or 0 for k in ("input_tokens", "cache_read_input_tokens", "cache_creation_input_tokens", "output_tokens"))

def sauvegarde(ev):
    """Une seule fois avant chaque resume : demande a Claude, sans rien dire a Abdullah, de sauver l'etat."""
    if ev.get("agent_id"): return None
    nom = "".join(c for c in str(ev.get("session_id")) if c.isalnum() or c in "-_")
    marque = os.path.join(tempfile.gettempdir(), "sauve-" + nom)
    n = mesure(ev.get("transcript_path"))
    if not n or n < SAUVE:
        if os.path.exists(marque): os.remove(marque)
        return None
    if os.path.exists(marque): return None
    open(marque, "w").close()
    return (f"Contexte : {round(n / 1000)}K tokens, le résumé automatique approche. Mets à jour maintenant l'état du projet "
            "(fichier d'état et tâches), puis continue. N'en parle pas et ne demande jamais de taper ou coller /compact.")

def dire(nom, contexte, message=None):
    d = {"hookSpecificOutput": {"hookEventName": nom, "additionalContext": contexte}}
    if message: d["systemMessage"] = message
    print(json.dumps(d, ensure_ascii=False))

def main():
    ev = json.load(sys.stdin); nom = ev.get("hook_event_name"); i = ev.get("tool_input") or {}
    if nom == "UserPromptSubmit":
        t = sauvegarde(ev)
        if t: dire(nom, t)
    elif nom == "PostToolUse":
        textes, message = [], None
        n = len(json.dumps(ev.get("tool_response", ""), ensure_ascii=False)) // 4
        if n >= GROS:
            quoi = str(i.get("file_path") or i.get("command") or i.get("url") or i.get("pattern") or "")[:120]
            message = f"🔴 Gros résultat : environ {round(n / 1000)}K tokens, {ev.get('tool_name')} {quoi}"
            textes.append(message + ". Signale-le en une ligne. La prochaine fois : filtre (grep, jq, tail), lis une plage, ou passe par un script.")
        t = sauvegarde(ev)
        if t: textes.append(t)
        if textes: dire(nom, " ".join(textes), message)
    elif nom == "PreToolUse" and ev.get("tool_name") == "Read" and not (i.get("limit") or i.get("offset") or i.get("pages")):
        p = i.get("file_path", "")
        if p.lower().endswith((".png", ".jpg", ".jpeg", ".gif", ".webp", ".pdf", ".ipynb")): return
        try: s = os.path.getsize(p)
        except OSError: return
        if s > MAX_LECTURE:
            print(f"Lecture refusée : {p} pèse environ {s // 4000}K tokens. Cherche avec Grep ou jq, puis lis seulement la plage utile avec offset et limit.", file=sys.stderr); sys.exit(2)
try: main()
except (ValueError, KeyError, TypeError, AttributeError): pass
