"""How large should a change be? Section 5.4.

Every changed line has a chance `error` of being wrong, and one wrong line
sinks the whole change."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import Rng, reason, total
from sis.theory import best_step


def attempt(size, error, rng):
    """Lines that enter the body after one attempt."""
    return 0 if any(rng.unit() < error for _ in range(size)) else size


def yield_of(size, error, tries=20000, seed=1):
    rng = Rng(seed + size)
    got = [attempt(size, error, rng) for _ in range(tries)]
    return sum(got) / tries, sum(g > 0 for g in got) / tries


def self_tuning(error, cycles=2000, seed=3, target=1 / math.e):
    """Nobody tells the loop its error rate."""
    rng, size, trail = Rng(seed), 1.0, []
    for _ in range(cycles):
        good = attempt(max(1, round(size)), error, rng)
        size *= math.exp(0.06 * (1 - target)) if good else math.exp(-0.06 * target)
        size = max(size, 1.0)
        trail.append(size)
    return trail


if __name__ == "__main__":
    for error in (0.02, 0.05, 0.10):
        print(f"error {error:.0%}: best step {best_step(error):.1f} lines")
    print("\nlines  accepted  lines gained per attempt   (error 5%)")
    for size in (1, 5, 10, 20, 40, 80):
        gained, accepted = yield_of(size, 0.05)
        print(f"{size:5d}   {accepted:6.1%}   {gained:.2f}")
    for error in (0.02, 0.05, 0.10):
        trail = self_tuning(error)
        print(f"self-tuning at error {error:.0%}: "
              f"settles near {total(trail[-1000:]) / 1000:.0f} lines")
    reason("5.4")
