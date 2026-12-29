"""What if a never is false on the first day? Section 3.3.

The game of game.py, with one more wish: that no player ever loses seven
times in a row. First we write it as a never, then as something to improve."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from game import INTENT, SEED, SKILLS, Turn

from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Measure,
                 Rng, reason)


def losing_streak(body, case=0, evenings=6, rounds=60):
    """The longest run of defeats of any player in a few evenings."""
    worst = 0
    for i, skill in enumerate(SKILLS):
        for evening in range(evenings):
            rng = Rng(5000 + 100 * i + evening + 1000 * case)
            (level, up, down), run = body, 0
            for _ in range(rounds):
                if rng.unit() < 1 / (1 + math.exp(12 * (level - skill))):
                    level, run = level + up, 0
                else:
                    level, run = level - down, run + 1
                    worst = max(worst, run)
                level = min(max(level, 0.0), 1.0)
    return worst


NEVER = Invariant("nobody loses seven times in a row",
                  lambda body: losing_streak(body) < 7)
BETTER = Measure("losing streak", losing_streak, weight=0.5)


def run(invariants=(), measures=(), cycles=500):
    intent = Intent(INTENT.purpose, INTENT.invariants + invariants,
                    INTENT.measures + measures)
    loop = Loop(Judge(intent, trials=5, doubt=1.0), Budget(cycles * 8),
                lambda old, new: True, Turn(), SEED, Ledger())
    loop.run()
    marks = [entry["mark"] for entry in loop.ledger.entries()]
    return loop.body, marks.count("+"), len(marks) - 1


if __name__ == "__main__":
    print(f"longest losing streak on the first day: {losing_streak(SEED)}")
    for title, args in (("as a never ", dict(invariants=(NEVER,))),
                        ("as a better", dict(measures=(BETTER,)))):
        body, accepted, tried = run(**args)
        print(f"{title}: {accepted:2d} accepted of {tried} attempts, "
              f"longest losing streak {losing_streak(body)}")
    reason("3.3")
