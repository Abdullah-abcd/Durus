#!/usr/bin/env python3
"""Writes app/src/main/assets/quran_dispo.tsv from a strict measure (which surahs are found for each reciter).

Usage: scripts/dispo_sourates.py resultat-strict.tsv
Input, tab separated: Arabic name of the reciter, surah number, two counts of search results, two empty, then, only
when SurahPick accepted a video: its length in seconds, its channel, its title (else the titles it refused).
"""
import csv
import pathlib
import sys

found = {}
with open(sys.argv[1], encoding="utf-8", newline="") as f:
    for row in csv.reader(f, delimiter="\t", quoting=csv.QUOTE_NONE):
        if len(row) >= 7 and row[1].isdigit() and 1 <= int(row[1]) <= 114:
            bits = found.setdefault(row[0].strip(), ["0"] * 114)
            if len(row) == 9 and row[6].isdigit():
                bits[int(row[1]) - 1] = "1"
out = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/assets/quran_dispo.tsv"
out.write_text("".join(f"{name}\t{''.join(bits)}\n" for name, bits in found.items()), encoding="utf-8")
print(out, len(found), "reciters,", sum(b.count("1") for b in found.values()), "surahs")
