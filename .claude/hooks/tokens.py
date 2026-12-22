#!/usr/bin/env python3
"""Gardien des tokens. Mesure le contexte, signale les gros resultats, bloque les lectures geantes."""
import datetime, json, os, sys
for f in (sys.stdin, sys.stdout, sys.stderr): f.reconfigure(encoding="utf-8")
ORANGE, ROUGE = 100_000, 200_000      # taille du contexte
GROS = 8_000                          # tokens estimes pour un seul resultat
COLLE = "Colle dans ce chat : /compact Résume à environ 10 % : objectif, décisions et raisons, tâches ouvertes, fichiers modifiés, erreurs en cours, prochaine étape. Supprime les sorties d'outils."
MAX_LECTURE = 60_000                  # octets, sans offset ni limit

def mesure(path):
    """Taille du contexte a la derniere reponse, et minutes ecoulees depuis."""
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
        n = sum(u.get(k) or 0 for k in ("input_tokens", "cache_read_input_tokens", "cache_creation_input_tokens", "output_tokens"))
        try: age = (datetime.datetime.now(datetime.timezone.utc) - datetime.datetime.fromisoformat(d["timestamp"].replace("Z", "+00:00"))).total_seconds() / 60
        except (KeyError, ValueError): age = 0
        return n, age

def main():
    ev = json.load(sys.stdin); nom = ev.get("hook_event_name"); i = ev.get("tool_input") or {}
    if nom == "UserPromptSubmit":
        r = mesure(ev.get("transcript_path"))
        if not r or r[0] < ORANGE: return
        k, froid = round(r[0] / 1000), r[1] > 60
        if r[0] >= ROUGE:
            t = f"🔴 Contexte : {k}K tokens. " + COLLE
        else:
            t = f"🟠 Contexte : {k}K tokens" + (", cache froid" if froid else "") + ". Quand cette tâche est finie : /compact"
        print(json.dumps({"systemMessage": t, "hookSpecificOutput": {"hookEventName": nom, "additionalContext": "Commence ta réponse par cette ligne exacte, puis réponds : " + t}}, ensure_ascii=False))
    elif nom == "PostToolUse":
        n = len(json.dumps(ev.get("tool_response", ""), ensure_ascii=False)) // 4
        if n < GROS: return
        quoi = str(i.get("file_path") or i.get("command") or i.get("url") or i.get("pattern") or "")[:120]
        t = f"🔴 Gros résultat : environ {round(n / 1000)}K tokens, {ev.get('tool_name')} {quoi}"
        print(json.dumps({"systemMessage": t, "hookSpecificOutput": {"hookEventName": nom, "additionalContext": t + ". Signale-le en une ligne. La prochaine fois : filtre (grep, jq, tail), lis une plage, ou passe par un script."}}, ensure_ascii=False))
    elif nom == "PreToolUse" and ev.get("tool_name") == "Read" and not (i.get("limit") or i.get("offset") or i.get("pages")):
        p = i.get("file_path", "")
        if p.lower().endswith((".png", ".jpg", ".jpeg", ".gif", ".webp", ".pdf", ".ipynb")): return
        try: s = os.path.getsize(p)
        except OSError: return
        if s > MAX_LECTURE:
            print(f"Lecture refusée : {p} pèse environ {s // 4000}K tokens. Cherche avec Grep ou jq, puis lis seulement la plage utile avec offset et limit.", file=sys.stderr); sys.exit(2)
try: main()
except (ValueError, KeyError, TypeError, AttributeError): pass
