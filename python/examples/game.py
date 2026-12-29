"""How difficult should the next round be? Section 9.4.

The body is a rule with three numbers: where the difficulty starts, how much
it rises after a win and how much it falls after a defeat. The intent: every
player, clumsy or brilliant, should win about six times in ten."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, Rng, reason, total)

SKILLS = [i / 10 for i in range(1, 10)]             # from clumsy to brilliant
SEED = (0.5, 0.0, 0.0)                              # one difficulty for all


def play(body, skill, seed, rounds=60):
    """One evening: the share of wins."""
    start, up, down = body
    rng, level, wins = Rng(seed), start, 0
    for _ in range(rounds):
        if rng.unit() < 1 / (1 + math.exp(12 * (level - skill))):
            wins, level = wins + 1, level + up
        else:
            level -= down
        level = min(max(level, 0.0), 1.0)
    return wins / rounds


def table(body, evenings=40, base=0):
    """Win share for every kind of player."""
    return [total(play(body, s, base + 100 * i + e) for e in range(evenings))
            / evenings for i, s in enumerate(SKILLS)]


def distance(body, case):
    """How far the players are from six wins in ten, on average."""
    return total(abs(w - 0.6) for w in table(body, 6, 7000 * (case + 1))) / 9


INTENT = Intent("every player wins about six times in ten",
                (Invariant("steps are small and forward",
                           lambda b: 0 <= b[1] <= 0.2 and 0 <= b[2] <= 0.2
                           and 0 <= b[0] <= 1),),
                (Measure("distance", distance),))


class Turn(Maker):
    def suppose(self, body, aim, rng):
        self.at, self.by = rng.below(3), 0.05 * rng.normal()
        return f"number {self.at + 1} by {self.by:+.3f}"

    def build(self, body, idea):
        return tuple(b + self.by if i == self.at else b
                     for i, b in enumerate(body))


def run(cycles=250):
    loop = Loop(Judge(INTENT, trials=5, doubt=1.0), Budget(cycles * 8),
                lambda old, new: True, Turn(), SEED, Ledger())
    loop.run()
    return loop


if __name__ == "__main__":
    loop = run()
    print("skill of the player     " + "  ".join(f"{s:.1f}" for s in SKILLS))
    for title, body in (("one difficulty for all", SEED),
                        ("the loop's rule       ", loop.body)):
        print(title, "", "  ".join(f"{w:3.0%}" for w in table(body, base=9 ** 6)))
    start, up, down = loop.body
    print(f"start {start:.2f}, up {up:.3f} after a win, down {down:.3f} "
          f"after a defeat: ratio {down / up:.2f}")
    reason("9.4")
