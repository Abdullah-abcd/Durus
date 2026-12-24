"""Writes fsrs6-reference.json: 200 review sequences computed by py-fsrs, the official Python library.

    pip install fsrs==6.3.4 && python3 generate_fsrs6_reference.py

Default parameters, retention 0.90, no fuzz, no learning steps: one press gives an interval in whole days.
Sequences 0-139 use the two buttons of Durus (1 and 3), 140-199 all four ratings.
Each step is [rating, days since the last review, stability, difficulty, interval, recall probability before].
"""
import json
import pathlib
import random
from datetime import datetime, timedelta, timezone
from importlib.metadata import version

from fsrs import Card, Rating, Scheduler

rng = random.Random(20261224)
scheduler = Scheduler(desired_retention=0.9, learning_steps=(), relearning_steps=(), enable_fuzzing=False)
sequences = []
for n in range(200):
    ratings, weights = ((1, 3), (3, 7)) if n < 140 else ((1, 2, 3, 4), (2, 2, 5, 2))
    card, now, interval, steps = Card(card_id=n + 1), datetime(2026, 1, 1, tzinfo=timezone.utc), 0, []
    for i in range(rng.randint(1, 15)):
        elapsed = 0
        if i > 0:
            # On time, same day, early, late, very late.
            elapsed = rng.choices(
                (interval, 0, rng.randint(0, interval), interval + rng.randint(1, 10), interval * 3 + rng.randint(0, 400)),
                (10, 2, 3, 4, 1),
            )[0]
            elapsed = min(elapsed, 20000)
        now += timedelta(days=elapsed)
        recall = scheduler.get_card_retrievability(card, now)
        rating = rng.choices(ratings, weights)[0]
        try:
            card, _ = scheduler.review_card(card, Rating(rating), now)
        except OverflowError:  # datetime stops at year 9999
            break
        interval = (card.due - now).days
        steps.append([rating, elapsed, card.stability, card.difficulty, interval, recall])
        if now.year > 5000:
            break
    sequences.append(steps)

out = pathlib.Path(__file__).with_name("fsrs6-reference.json")
head = json.dumps({"library": "py-fsrs", "version": version("fsrs"), "parameters": list(scheduler.parameters), "retention": 0.9})
out.write_text(head[:-1] + ', "sequences": [\n' + ",\n".join(json.dumps(s) for s in sequences) + "\n]}\n")
print(len(sequences), "sequences,", sum(map(len, sequences)), "reviews")
