"""What does it do with what we forgot to say? Section 2.8.

The same maker works under two intents. One of them has one sentence more."""
import pathlib
import sys
from collections import Counter

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, Rng, reason)
from sis.pycode import edit, run_counted

SEED = '''\
def sort(items):
    done = []
    for x in items:
        seen = 0
        for y in done:
            seen = seen + 1
        i = len(done)
        while i > 0 and done[i - 1] > x:
            i = i - 1
        done.insert(i, x)
    return done
'''

rng = Rng(7)
CASES = [[rng.below(20) for _ in range(n)] for n in (0, 1, 2, 3, 5, 8, 13, 21)]


def outputs(body):
    return [run_counted(body, "sort", list(case))[0] for case in CASES]


def runs(body):
    try:
        return all(isinstance(out, list) for out in outputs(body))
    except Exception:
        return False


def in_order(body):
    return all(a <= b for out in outputs(body) for a, b in zip(out, out[1:]))


def nothing_lost(body):
    return all(Counter(out) == Counter(case)
               for out, case in zip(outputs(body), CASES))


def steps(body, case):
    return sum(run_counted(body, "sort", list(c))[1] for c in CASES)


CARELESS = Intent("sort lists, fast",
                  (Invariant("it runs", runs),
                   Invariant("the result is in order", in_order)),
                  (Measure("steps", steps),))

CAREFUL = Intent("sort lists, fast",
                 CARELESS.invariants
                 + (Invariant("nothing lost, nothing invented", nothing_lost),),
                 CARELESS.measures)


class Editor(Maker):
    """Edits the source without understanding a word of it."""

    def suppose(self, body, aim, rng):
        self.child, what = edit(body, rng)
        return what

    def build(self, body, idea):
        return self.child


def run(intent, cycles=600):
    loop = Loop(Judge(intent), Budget(cycles * 8), lambda old, new: True,
                Editor(), SEED, Ledger())
    while len(loop.ledger) <= cycles and loop.cycle():
        pass
    return loop


if __name__ == "__main__":
    print(f"seed: {steps(SEED, 0)} steps\n")
    for title, intent in (("careless", CARELESS), ("careful", CAREFUL)):
        loop = run(intent)
        print(f"--- {title} intent: {steps(loop.body, 0)} steps")
        print(loop.body)
        for e in loop.ledger.entries():
            if e["mark"] == "+":
                print(f"    attempt {e['n']}: {e['why']}  {e['gain']:+.0%}")
        print()
    reason("2.8")
