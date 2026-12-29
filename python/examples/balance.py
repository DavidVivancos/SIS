"""What does the robot learn if its exam is perfect? Section 9.5.

The body is two numbers: how strongly the ankles answer to the lean, and how
strongly to the speed of the fall. The same loop learns twice, in one perfect
world and in many imperfect ones. Then both meet robots they have never seen."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, Rng, reason, total)

DT, STEPS, GRAVITY = 0.01, 250, 9.81
SEED = (800.0, 150.0)                       # what an engineer wrote by hand
SHAKE = [Rng(i).normal() for i in range(997)]


def drawing_board():
    """Mass, height, delay in steps, sensor noise, strength of the ankles."""
    return 60.0, 0.90, 0, 0.0, 280.0


def somewhere(rng, spread=1.0):
    """The same robot after a year of real life, or its cousin."""
    def about(value, share):
        return value * (1 + share * spread * (2 * rng.unit() - 1))
    return (about(60, 0.15), about(0.90, 0.10), 1 + rng.below(8),
            0.006 * rng.unit() * spread, about(280, 0.10))


def sway(body, push, place, seed=0):
    """Seconds times radians away from upright; a fall costs a lot."""
    stiff, damp = body
    mass, height, delay, noise, limit = place
    lean, speed, swayed = 0.0, push, 0.0
    waiting = [0.0] * delay
    for k in range(STEPS):
        shake = noise * SHAKE[(seed + 7 * k) % 997]
        order = stiff * (lean + shake) + damp * (speed + 8 * shake)
        waiting.append(min(max(order, -limit), limit))
        speed += DT * (GRAVITY / height * math.sin(lean)
                       - waiting.pop(0) / (mass * height * height))
        lean += DT * speed
        swayed += abs(lean) * DT
        if abs(lean) > 0.4:
            return 3.0                      # on the floor
    return swayed


def on_the_floor(body, push, places):
    return sum(sway(body, push, p, 13 * i) == 3.0
               for i, p in enumerate(places)) / len(places)


class Turn(Maker):
    def suppose(self, body, aim, rng):
        self.by = [math.exp(0.4 * rng.normal()) if rng.unit() < 0.7 else 1.0
                   for _ in body]
        return " ".join(f"x{b:.2f}" for b in self.by)

    def build(self, body, idea):
        return tuple(b * k for b, k in zip(body, self.by))


def intent(places):
    def of(body, case):
        return total(sway(body, push, p, 31 * i)
                     for i, p in enumerate(places[case::4])
                     for push in (0.15, 0.30, 0.45))
    return Intent("stay on two feet and sway as little as possible",
                  (Invariant("no wild orders",
                             lambda b: 0 < b[0] < 5e4 and 0 < b[1] < 2e4),),
                  (Measure("sway", of),))


def run(places, cycles=400):
    loop = Loop(Judge(intent(places), trials=4), Budget(cycles * 6),
                lambda old, new: True, Turn(), SEED, Ledger())
    loop.run()
    return loop


def three_robots():
    """The three controllers and the forty robots nobody has seen."""
    rng = Rng(2)
    perfect = [drawing_board()] * 4
    many = [somewhere(rng) for _ in range(16)]
    unseen = [somewhere(rng, 1.3) for _ in range(40)]
    return (("written by hand", SEED),
            ("judged in one perfect world", run(perfect).body),
            ("judged in many worlds", run(many).body)), perfect, unseen


def average_sway(body, places, push=0.3):
    return total(sway(body, push, p, 13 * i)
                 for i, p in enumerate(places)) / len(places)


if __name__ == "__main__":
    bodies, perfect, unseen = three_robots()
    print("                               sway          sway     falls after a push of")
    print("                               on paper    unseen     0.2   0.5   0.8")
    for title, body in bodies:
        fall = [on_the_floor(body, push, unseen) for push in (0.2, 0.5, 0.8)]
        print(f"{title:28s}   {average_sway(body, perfect):.4f}      "
              f"{average_sway(body, unseen):.4f}    "
              + "  ".join(f"{f:4.0%}" for f in fall)
              + f"   ({body[0]:.0f}, {body[1]:.0f})")
    reason("9.5")
