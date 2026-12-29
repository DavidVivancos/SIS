"""What does it cost to improve the improver? Section 10.3.

The body of the outer loop is the maker of the inner one: three numbers that
say how it chooses its steps. Then we try both makers on problems that
neither loop has seen. It needs a minute or two."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))

from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, Rng, reason, total)

PROBLEMS = {                                 # a function and its textbook start
    "sine": (math.sin, (0, 1, 0, -1 / 6)),
    "exponential": (lambda x: math.exp(-x), (1, -1, 1 / 2, -1 / 6)),
    "logarithm": (lambda x: math.log(1 + x), (0, 1, -1 / 2, 1 / 3)),
    "root": (lambda x: math.sqrt(1 + x), (1, 1 / 2, -1 / 8, 1 / 16)),
    "cosine": (math.cos, (1, 0, -1 / 2, 0)),
    "inverse": (lambda x: 1 / (1 + x), (1, -1, 1, -1)),
    "arctangent": (math.atan, (0, 1, 0, -1 / 3)),
    "bell": (lambda x: math.exp(-x * x), (1, 0, -1, 0)),
}
STUDY = ("sine", "exponential", "logarithm", "root")
UNSEEN = ("cosine", "inverse", "arctangent", "bell")
GRID = [i / 40 for i in range(41)]
ORIGINAL = (-6.0, -1.0, 0.5)                 # smallest step, largest step (powers
                                             # of ten), how often to move together


def inner(maker_body, problem, seed, attempts=250):
    """Run the inner loop; return the logarithm of the error after each try."""
    f, body = PROBLEMS[problem]
    points = [(x, f(x)) for x in GRID[::-1]]

    def error(c, limit):
        """The largest error, or nothing if it is not below the limit."""
        worst, (c0, c1, c2, c3) = 0.0, c
        for x, y in points:
            e = abs(((c3 * x + c2) * x + c1) * x + c0 - y)
            if e > worst:
                worst = e
                if e >= limit:
                    return None
        return worst

    low, high, together = maker_body
    rng, best, trail = Rng(seed), error(body, 9.0), []
    for _ in range(attempts):
        size = 10 ** (low + (high - low) * rng.unit())
        one = None if rng.unit() < together else rng.below(4)
        child = tuple(c + size * rng.normal() if one in (None, i) else c
                      for i, c in enumerate(body))
        e = error(child, best)
        if e is not None:
            body, best = child, e
        trail.append(math.log10(best))
    return trail


def result(maker_body, case):
    """How many zeros after the decimal point: -3 is an error of 0.001."""
    problem = STUDY[case % len(STUDY)]
    return inner(maker_body, problem, 1000 + case)[-1]


class Retune(Maker):
    """Changes how the inner maker chooses its steps, blindly."""

    def suppose(self, body, aim, rng):
        one = None if rng.unit() < 0.5 else rng.below(3)
        self.by = [(rng.normal() * size if one in (None, i) else 0.0)
                   for i, size in enumerate((1.0, 0.5, 0.25))]
        return " ".join(f"{b:+.2f}" for b in self.by)

    def build(self, body, idea):
        return tuple(b + by for b, by in zip(body, self.by))


INTENT = Intent(
    "reach a smaller error with the same budget",
    (Invariant("a sensible maker",
               lambda b: -9 < b[0] < b[1] < 0 and 0 <= b[2] <= 1),),
    (Measure("error", result),))


def run(cycles=100):
    loop = Loop(Judge(INTENT, trials=48, doubt=1.0), Budget(cycles * 50),
                lambda old, new: True, Retune(), ORIGINAL, Ledger())
    loop.run()
    return loop


def compare(before, after, problems, runs=30):
    """Typical error trails of two makers on the same problems and seeds."""
    trails = []
    for maker_body in (before, after):
        every = [inner(maker_body, p, 50000 + r) for p in problems
                 for r in range(runs)]
        trails.append([total(t[i] for t in every) / len(every)
                       for i in range(len(every[0]))])
    return trails


if __name__ == "__main__":
    loop = run()
    print("original maker", ORIGINAL)
    print("improved maker", tuple(round(b, 2) for b in loop.body))
    for title, problems in (("studied", STUDY), ("never seen", UNSEEN)):
        old, new = compare(ORIGINAL, loop.body, problems)
        same = next((i + 1 for i, v in enumerate(new) if v <= old[-1]), None)
        print(f"{title:10s}  error after 250 attempts: {10 ** old[-1]:.5f} -> "
              f"{10 ** new[-1]:.5f};  the old result is reached in {same} attempts")
    reason("10.3")
