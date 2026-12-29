"""Can it find an answer that nobody has given it? Section 2.7.

A sine for a machine that has none: three coefficients, four multiplications."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, reason)

POINTS = [i * math.pi / 512 for i in range(257)]        # 0 to 90 degrees
TRUTH = [(x, x * x, math.sin(x)) for x in POINTS]
TAYLOR = (1.0, -1 / 6, 1 / 120)                         # what the textbook says


def sine(c, x):
    x2 = x * x
    return x * (c[0] + x2 * (c[1] + x2 * c[2]))


def worst_error(c, case=0):
    a, b, d = c
    return max(abs(x * (a + x2 * (b + x2 * d)) - y) for x, x2, y in TRUTH)


INTENT = Intent(
    purpose="sine from 0 to 90 degrees in four multiplications",
    invariants=(Invariant("three coefficients", lambda c: len(c) == 3),
                Invariant("no wild numbers", lambda c: max(map(abs, c)) < 2)),
    measures=(Measure("worst error", worst_error),),
)


class Nudge(Maker):
    """Moves one coefficient, or all of them together, by a blind amount."""

    def __init__(self, low=-6.0, high=-1.0, together=0.5):
        self.low, self.high, self.together = low, high, together

    def suppose(self, body, aim, rng):
        size = 10 ** (self.low + (self.high - self.low) * rng.unit())
        one = rng.below(len(body))
        if rng.unit() < self.together:
            one = None
        self.move = [size * rng.normal() if one in (None, i) else 0.0
                     for i in range(len(body))]
        return "nudge " + " ".join(f"{m:+.1e}" for m in self.move)

    def build(self, body, idea):
        return tuple(b + m for b, m in zip(body, self.move))


def run(cycles=20000):
    loop = Loop(Judge(INTENT), Budget(cycles * 4), lambda old, new: True,
                Nudge(), TAYLOR, Ledger())
    trail, n = [(0, worst_error(TAYLOR))], 0
    while loop.cycle():
        n += 1
        if loop.ledger.lines[-1].split("\t")[1] == "+":
            trail.append((n, worst_error(loop.body)))
    return loop, trail


if __name__ == "__main__":
    loop, trail = run()
    for title, body in ("textbook", TAYLOR), ("the loop", loop.body):
        print(f"{title}   {worst_error(body):.6f}   "
              f"({', '.join(f'{c:.7f}' for c in body)})")
    print(f"{len(trail) - 1} improvements in {len(loop.ledger) - 1} attempts, "
          f"{worst_error(TAYLOR) / worst_error(loop.body):.0f} times better")
    reason("2.7")
