"""How many multiplications does a blur need? Section 9.3.

The body is a recipe of passes over the image. The judge never looks at a
picture: it calculates how far any pixel of any image could move."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, reason, total)


def bell(radius, width):
    line = [math.exp(-(i * i) / (2 * width * width))
            for i in range(-radius, radius + 1)]
    whole = total(line)
    return [v / whole for v in line]


ROW = bell(4, 1.4)
KERNEL = [[a * b for a in ROW] for b in ROW]        # nine by nine, by the book
SEED = (("both", tuple(tuple(r) for r in KERNEL)),)


def spread(grid, name, weights):
    """Apply one pass of the recipe to a grid."""
    if name == "both":
        rows = weights
    else:
        rows = [list(weights)] if name == "across" else [[w] for w in weights]
    h, w = len(rows), len(rows[0])
    out = [[0.0] * (len(grid[0]) + w - 1) for _ in range(len(grid) + h - 1)]
    for y, line in enumerate(grid):
        for x, value in enumerate(line):
            if value:
                for j, row in enumerate(rows):
                    for i, k in enumerate(row):
                        out[y + j][x + i] += value * k
    return out


def effect(body):
    """What the whole recipe does to a single white dot."""
    grid = [[1.0]]
    for name, weights in body:
        grid = spread(grid, name, weights)
    return grid


def worst_change(body):
    """Levels of 255 by which any pixel of any image could differ."""
    grid, size = effect(body), len(KERNEL)
    h, w = len(grid), len(grid[0])
    top, left = (h - size) // 2, (w - size) // 2
    moved = 0.0
    for y in range(min(0, top), max(h, top + size)):
        for x in range(min(0, left), max(w, left + size)):
            new = grid[y][x] if 0 <= y < h and 0 <= x < w else 0.0
            j, i = y - top, x - left
            old = KERNEL[j][i] if 0 <= j < size and 0 <= i < size else 0.0
            moved += abs(new - old)
    return 255 * moved


def multiplications(body, case=0):
    """Per pixel of the image."""
    return sum(sum(map(len, w)) if name == "both" else len(w)
               for name, w in body)


class Cook(Maker):
    """Knows five things one can do to a recipe, not which of them is wise."""

    def suppose(self, body, aim, rng):
        self.rng = rng
        self.what = rng.pick(["split", "trim", "nudge", "drop", "merge"])
        self.at = rng.below(len(body))
        return f"{self.what} pass {self.at + 1}"

    def build(self, body, idea):
        body = list(body)
        name, w = body[self.at]
        if self.what == "split" and name == "both":
            across = tuple(total(col) for col in zip(*w))
            down = tuple(total(row) for row in w)
            body[self.at:self.at + 1] = [("across", across), ("down", down)]
        elif self.what == "trim" and name != "both" and len(w) > 2:
            inner = w[1:-1]
            body[self.at] = (name, tuple(v / total(inner) for v in inner))
        elif self.what == "nudge" and name != "both":
            i, by = self.rng.below(len(w)), 0.003 * self.rng.normal()
            line = list(w)
            line[i] += by
            line[-1 - i] = line[i]
            body[self.at] = (name, tuple(v / total(line) for v in line))
        elif self.what == "drop" and len(body) > 1:
            del body[self.at]
        elif self.what == "merge" and len(body) > 1:
            body[self.at], body[self.at - 1] = body[self.at - 1], body[self.at]
        return tuple(body)


def run(allowed, cycles=1500):
    """`allowed`: how many levels of 255 a pixel may change, at the very most."""
    intent = Intent(
        "the same blur, cheaper",
        (Invariant("something is left", lambda b: len(b) > 0),
         Invariant(f"no pixel moves by more than {allowed}",
                   lambda b: worst_change(b) <= allowed)),
        (Measure("multiplications", multiplications),
         Measure("worst change", lambda b, case: 1 + worst_change(b),
                 weight=0.01)))
    loop = Loop(Judge(intent), Budget(cycles * 5), lambda old, new: True,
                Cook(), SEED, Ledger())
    trail = [(multiplications(SEED), 0.0)]
    while loop.cycle():
        trail.append((multiplications(loop.body), worst_change(loop.body)))
    return loop, trail


if __name__ == "__main__":
    print(f"by the book: {multiplications(SEED)} multiplications per pixel")
    print("allowed change   multiplications   proven worst change   passes")
    for allowed in (0.5, 1, 2, 4, 8, 16, 32):
        loop, _ = run(allowed)
        print(f"{allowed:9.1f}        {multiplications(loop.body):6d}   "
              f"{worst_change(loop.body):15.2f}            {len(loop.body)}")
    reason("9.3")
