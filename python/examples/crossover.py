"""When does a fixed judge stop being useful? Section 4.6.

One judge stays for ever as it was on the first day. The other one grows."""
import math
import pathlib
import sys
from statistics import NormalDist

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import Rng, reason
from sis.theory import crossover, viability

GAIN, LOSS, NOISE = 0.010, 0.010, 0.020     # what changes do; how badly we see
PHI = NormalDist().cdf


def chance(quality):
    """How often a proposal is a real improvement, at this quality."""
    return 0.5 * (1 - quality)


def judge(trials):
    """False accept rate and false reject rate of a judge with this many trials."""
    error = NOISE / math.sqrt(trials)
    a = 1 - PHI((GAIN / 2 + LOSS) / error)
    b = PHI((GAIN / 2 - GAIN) / error)
    return a, b


def experiment(cycles=6000, rising=False, trials=4, seed=1):
    """Returns (cycle, true quality, claimed quality, trials) over time."""
    rng, quality, claimed = Rng(seed), 0.10, 0.10
    trail, accepted = [], 0
    for n in range(1, cycles + 1):
        good = rng.unit() < chance(quality)
        effect = GAIN if good else -LOSS
        seen = effect + NOISE / math.sqrt(trials) * rng.normal()
        if seen > GAIN / 2:
            quality = min(max(quality + effect, 0.0), 1.0)
            claimed += seen
            accepted += 1
        if rising and n % 200 == 0:
            a, b = judge(trials)
            p = (accepted / 200 - a) / ((1 - b) - a)     # read from the ledger
            p = min(max(p, 0.002), 0.98)
            while viability(p, *judge(trials), GAIN, LOSS) < 4:
                trials += 1
            accepted = 0
        elif n % 200 == 0:
            accepted = 0
        trail.append((n, quality, claimed, trials))
    return trail


if __name__ == "__main__":
    a, b = judge(4)
    p = crossover(a, b, GAIN, LOSS)
    print(f"judge with 4 trials: false accepts {a:.1%}, false rejects {b:.1%}")
    print(f"crossover p* = {p:.3f}, reached at quality {1 - 2 * p:.2f}\n")
    fixed, rising = experiment(), experiment(rising=True)
    print("cycle    fixed judge            rising judge")
    print("         real  claimed          real  claimed  trials")
    for i in (0, 499, 999, 1999, 3999, 5999):
        f, r = fixed[i], rising[i]
        print(f"{f[0]:5d}    {f[1]:.2f}  {f[2]:.2f}             "
              f"{r[1]:.2f}  {r[2]:.2f}     {r[3]}")
    reason("4.6")
