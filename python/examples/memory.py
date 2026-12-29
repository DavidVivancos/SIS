"""How much is a failure worth? Section 7.3.

The first program of the book, with and without a memory."""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from hello_loop import ABC, SEED, misses

from sis import Rng, reason


def attempts(remember, seed, limit=20000):
    """Tries until the program says hello, and the misses along the way."""
    rng, body, refused, trail = Rng(seed), SEED, set(), []
    while misses(body) and len(trail) < limit:
        at, letter = rng.below(len(body)), ABC[rng.below(len(ABC))]
        if remember and ((at, letter) in refused or body[at] == letter):
            continue                        # already paid for: costs nothing
        refused.add((at, letter))
        child = body[:at] + letter + body[at + 1:]
        if misses(child) < misses(body):
            body = child
        trail.append(misses(body))
    return trail


def experiment(runs=400):
    result = {}
    for remember in (False, True):
        trails = [attempts(remember, seed) for seed in range(runs)]
        mean = sum(map(len, trails)) / runs
        curve = [sum(t[i] if i < len(t) else 0 for t in trails) / runs
                 for i in range(1600)]
        result[remember] = (mean, curve)
    return result


if __name__ == "__main__":
    result = experiment()
    without, with_ = result[False][0], result[True][0]
    print(f"without memory: {without:.0f} attempts on average")
    print(f"with memory:    {with_:.0f} attempts on average")
    print(f"the ledger is worth a factor of {without / with_:.1f}")
    reason("7.3")
