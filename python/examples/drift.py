"""What happens to a program that nobody touches? Section 1.3.

A body is a point, and the world is a point that wanders. One copy is left
alone. The other one is given a blind loop."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import Rng, reason, total

SIZE = 12           # how many things about the world matter


def fitness(body, world):
    apart = total((b - w) ** 2 for b, w in zip(body, world))
    return math.exp(-apart / SIZE)


def experiment(days=2000, drift=0.03, tries=6, seed=11):
    rng = Rng(seed)
    world = [rng.normal() for _ in range(SIZE)]
    frozen, alive = list(world), list(world)
    trail = []
    for day in range(days):
        world = [w + drift * rng.normal() for w in world]       # the world moves
        for _ in range(tries):                                   # the loop answers
            child = list(alive)
            child[rng.below(SIZE)] += 0.3 * rng.normal()
            if fitness(child, world) > fitness(alive, world):
                alive = child
        trail.append((day, fitness(frozen, world), fitness(alive, world)))
    return trail


if __name__ == "__main__":
    trail = experiment()
    for day, frozen, alive in trail[::250] + trail[-1:]:
        print(f"day {day:5d}   frozen {frozen:.2f}   alive {alive:.2f}")
    reason("1.3")
