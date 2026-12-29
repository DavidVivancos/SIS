"""What does it change to be able to return? Section 7.4.

The world of crossover.py again, with its modest judge of four trials. In
one run whatever was accepted stays for ever. In the other, it can be undone."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from crossover import GAIN, LOSS, NOISE, chance

from sis import Rng, reason


def experiment(way_back, cycles=6000, trials=4, uses=25, seed=1):
    """Returns the quality over time and a count of what happened."""
    rng, quality, trail = Rng(seed), 0.10, []
    count = dict(accepted=0, harmful=0, undone=0, regretted=0)
    for _ in range(cycles):
        good = rng.unit() < chance(quality)
        effect = GAIN if good else -LOSS
        seen = effect + NOISE / math.sqrt(trials) * rng.normal()
        if seen > GAIN / 2:                              # the judge accepts
            count["accepted"] += 1
            count["harmful"] += not good
            before, quality = quality, min(quality + effect, 1.0)
            felt = effect + NOISE / math.sqrt(uses) * rng.normal()
            if way_back and felt < 0:                    # the world objects
                count["undone"] += 1
                count["regretted"] += good
                quality = before
        trail.append(quality)
    return trail, count


if __name__ == "__main__":
    for way_back in (False, True):
        trail, count = experiment(way_back)
        print("with the way back:   " if way_back else "without the way back:",
              f"quality {trail[-1]:.2f},", ", ".join(
                  f"{n} {what}" for what, n in count.items()))
    reason("7.4")
