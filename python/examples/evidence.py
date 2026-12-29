"""How many faults get past each kind of test? Section 4.2.

We take a correct program, plant blind faults in it, throw away the edits
that change nothing, and ask every kind of test to catch the rest."""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import Rng, reason
from sis.pycode import edit, run_counted

GOOD = '''\
def roman(n):
    text = ''
    for value, sign in [(1000, 'M'), (900, 'CM'), (500, 'D'), (400, 'CD'),
                        (100, 'C'), (90, 'XC'), (50, 'L'), (40, 'XL'),
                        (10, 'X'), (9, 'IX'), (5, 'V'), (4, 'IV'), (1, 'I')]:
        while n >= value:
            text = text + sign
            n = n - value
    return text
'''
WORTH = dict(M=1000, D=500, C=100, L=50, X=10, V=5, I=1)


def write(body, n):
    return run_counted(body, "roman", n)[0]


def read(text):
    """An independent road back: from letters to a number."""
    worth = [WORTH[c] for c in text]
    return sum(-w if w < max(worth[i:]) else w for i, w in enumerate(worth))


def there_and_back(body, numbers):
    """Write it, read it back: is it the same number?"""
    return all(read(write(body, n)) == n and "IIII" not in write(body, n)
               for n in numbers)


def well_formed(body, numbers):
    """V, L and D never appear twice."""
    return all(write(body, n).count(c) < 2 for n in numbers for c in "VLD")


rng = Rng(3)
SOME = [1 + rng.below(3999) for _ in range(39)]
ALL = range(1, 4000)

RUNGS = [
    ("it compiles", lambda b: compile(b, "b", "exec") is not None),
    ("one example", lambda b: write(b, 12) == "XII"),
    ("three examples", lambda b: write(b, 12) == "XII" and write(b, 4) == "IV"
                       and write(b, 2026) == "MMXXVI"),
    ("round trip, 39 numbers", lambda b: there_and_back(b, SOME)),
    ("round trip, all 3,999", lambda b: there_and_back(b, ALL)),
    ("round trip, well formed", lambda b: there_and_back(b, SOME)
                                and well_formed(b, SOME)),
]


def passes(test, body):
    try:
        return bool(test(body))
    except Exception:
        return False


def is_fault(body):
    """Compare with the good program on every number there is."""
    try:
        for n in SOME:                    # with a step limit first
            write(body, n)
        space = {}
        exec(compile(body, "b", "exec"), space)     # then at full speed
        return any(space["roman"](n) != TRUTH[n] for n in range(1, 4000))
    except Exception:
        return True


TRUTH = {n: write(GOOD, n) for n in range(1, 4000)}


def experiment(faults=2000):
    rng, planted, seen = Rng(5), [], {GOOD}
    while len(planted) < faults:
        body = GOOD
        for _ in range(1 + rng.below(3)):
            body, _ = edit(body, rng)
        if body not in seen:
            seen.add(body)
            if is_fault(body):
                planted.append(body)
    return [(name, [b for b in planted if passes(test, b)])
            for name, test in RUNGS]


if __name__ == "__main__":
    table = experiment()
    for name, left in table:
        print(f"{name:26s} lets through {len(left):5d} of 2000")
    for body in table[-2][1]:
        print("a survivor writes 9 as", write(body, 9), "and 19 as", write(body, 19))
    reason("4.2")
