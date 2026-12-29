"""The judge: the only part of the loop that has to be trusted."""
from dataclasses import dataclass
from math import sqrt

from .rng import total


@dataclass(frozen=True)
class Proof:
    mark: str           # "+" accept, "-" reject, "!" an invariant broke
    gain: float
    cost: int
    why: str = ""

    @property
    def accepted(self):
        return self.mark == "+"


class Judge:
    """Compares a child with its parent, never with a wish.

    trials: how many paired observations to take of each measure
    doubt:  how many standard errors the gain must clear
    least:  the smallest gain worth having
    """

    def __init__(self, intent, trials=1, doubt=0.0, least=0.0):
        self.intent = intent
        self.trials = trials
        self.doubt = doubt
        self.least = least

    def challenge(self, child, parent):
        cost = 0
        for rule in self.intent.invariants:             # what may never break
            cost += 1
            if not rule.holds(child):
                return Proof("!", 0.0, cost, f"broke: {rule.name}")
        gains = []
        for case in range(self.trials):                 # what may get better
            cost += 1
            gains.append(total(
                m.weight * m.gain(m.of(parent, case), m.of(child, case))
                for m in self.intent.measures))
        mean = total(gains) / len(gains)
        error = 0.0
        if len(gains) > 1:
            spread = total((g - mean) ** 2 for g in gains) / (len(gains) - 1)
            error = sqrt(spread / len(gains))
        sure = mean - self.doubt * error > self.least   # when in doubt, keep
        return Proof("+" if sure else "-", mean, cost)
