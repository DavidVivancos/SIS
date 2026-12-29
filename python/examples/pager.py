"""Which page should leave the memory? Section 9.2.

The body is three numbers that score every page. The judge replays recorded
traces. The rule of Belady, which knows the future, is there to compare."""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, Rng, reason)

FRAMES = 48
FIFO, LRU = (1.0, 0.0, 0.0), (0.0, 1.0, 0.0)     # age, idle time, use count


def workload(seed, length=5000):
    """A few hot pages, a long tail, and now and then somebody reads a file."""
    rng, trace, scan = Rng(seed), [], 0
    hot = [rng.below(1000) for _ in range(36)]
    while len(trace) < length:
        if scan:
            trace.append(5000 + scan)
            scan -= 1
        elif rng.unit() < 0.004:
            scan = 60 + rng.below(80)
        elif rng.unit() < 0.85:
            trace.append(hot[int(len(hot) * rng.unit() ** 1.6)])
        else:
            trace.append(rng.below(1000))
        if rng.unit() < 0.002:                       # habits change
            hot[rng.below(len(hot))] = rng.below(1000)
    return trace


def misses(body, trace):
    """Evict the page with the highest score."""
    age, idle, uses = body
    held, count = {}, 0
    for now, page in enumerate(trace):
        if page in held:
            entry = held[page]
            entry[1], entry[2] = now, entry[2] + 1
            continue
        count += 1
        if len(held) >= FRAMES:
            del held[max(held, key=lambda p: age * (now - held[p][0])
                         + idle * (now - held[p][1]) - uses * held[p][2])]
        held[page] = [now, now, 1]
    return count


def belady(trace):
    """The page needed furthest in the future leaves. No real system can."""
    nexts, later = [0] * len(trace), {}
    for i in range(len(trace) - 1, -1, -1):
        nexts[i] = later.get(trace[i], 10 ** 9)
        later[trace[i]] = i
    held, count = {}, 0
    for i, page in enumerate(trace):
        if page not in held:
            count += 1
            if len(held) >= FRAMES:
                del held[max(held, key=held.get)]
        held[page] = nexts[i]
    return count


SEEN = [workload(s) for s in (1, 2, 3)]             # what the loop may study
HIDDEN = [workload(s) for s in range(100, 110)]     # what it never sees


def rate(body, traces):
    return sum(misses(body, t) for t in traces) / sum(map(len, traces))


INTENT = Intent(
    "keep the pages that will be needed",
    (Invariant("three numbers per page, no more", lambda b: len(b) == 3),),
    (Measure("misses", lambda b, case: misses(b, SEEN[case])),))


class Turn(Maker):
    """Turns one of three knobs, blindly."""

    def suppose(self, body, aim, rng):
        self.at, self.by = rng.below(3), 10 ** (3 * rng.unit() - 2) * rng.normal()
        return f"knob {self.at} by {self.by:+.3f}"

    def build(self, body, idea):
        return tuple(b + self.by if i == self.at else b
                     for i, b in enumerate(body))


def run(cycles=150):
    loop = Loop(Judge(INTENT, trials=3, least=0.0005), Budget(cycles * 5),
                lambda old, new: True, Turn(), FIFO, Ledger())
    trail = [rate(loop.body, SEEN)]
    while loop.cycle():
        better = loop.ledger.lines[-1].split("\t")[1] == "+"
        trail.append(rate(loop.body, SEEN) if better else trail[-1])
    return loop, trail


if __name__ == "__main__":
    loop, trail = run()
    print("miss rate on traces the loop never saw")
    print(f"  first in, first out   {rate(FIFO, HIDDEN):.1%}")
    print(f"  least recently used   {rate(LRU, HIDDEN):.1%}")
    print(f"  the loop's own rule   {rate(loop.body, HIDDEN):.1%}   "
          f"{tuple(round(b, 2) for b in loop.body)}")
    floor = sum(map(belady, HIDDEN)) / sum(map(len, HIDDEN))
    print(f"  knowing the future    {floor:.1%}")
    reason("9.2")
