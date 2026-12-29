"""When should a loop sleep? Section 6.5.

Every day the software earns in proportion to its quality. Every cycle costs.
From time to time the world changes. Three owners run the same loop."""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import Rng, reason, total

WORTH = 10.0        # what perfect software earns in a day
COST = 6.0          # what one cycle of the loop costs
GAIN = 0.02         # what a real improvement adds


def experiment(policy, days=4000, seed=4):
    world, luck = Rng(seed), Rng(seed + 100)
    quality, balance, awake, trail = 0.5, 0.0, policy != "never", []
    recent, best, slept = [], quality, 0
    for day in range(days):
        if world.unit() < 1 / 500:                      # the world changes
            quality = max(quality - 0.15 - 0.2 * world.unit(), 0.05)
        run = policy == "always" or (policy == "metabolic" and awake)
        if run:
            balance -= COST
            won = luck.unit() < 0.35 * (1 - quality)
            if won:
                quality = min(quality + GAIN * (0.5 + luck.unit()), 1.0)
            recent = (recent + [won])[-60:]
        if policy == "metabolic":
            best = max(best, quality) if awake else best
            if awake and len(recent) == 60:             # is it still paying?
                earned = sum(recent) / 60 * GAIN * WORTH * 250
                if earned < COST:
                    awake, slept, best = False, 0, quality
            elif not awake:                             # one bell stays awake
                slept += 1
                if quality < best - 0.05 or slept > 1500:
                    awake, recent = True, []
        balance += WORTH * quality
        trail.append((day, quality, balance, run))
    return trail


if __name__ == "__main__":
    for policy in ("never", "always", "metabolic"):
        trail = experiment(policy)
        busy = sum(t[3] for t in trail) / len(trail)
        mean = total(t[1] for t in trail) / len(trail)
        print(f"{policy:10s} awake {busy:4.0%}   mean quality {mean:.2f}   "
              f"final balance {trail[-1][2]:8.0f}")
    reason("6.5")
