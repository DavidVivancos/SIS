"""The intent: why the software exists, what may never break,
and what may always get better."""
from dataclasses import dataclass, field
from typing import Callable, Tuple


@dataclass(frozen=True)
class Invariant:
    """Something that must hold in every body that ever runs."""
    name: str
    holds: Callable


def keep(name, of, today, slack=0.0):
    """An invariant taken from the present: no worse than today.

    The limit is fixed once, from the body of today. If it were
    taken from each parent, a little could be lost in every cycle."""
    limit = of(today) * (1 + slack)
    return Invariant(f"keep {name}", lambda body: of(body) <= limit)


@dataclass(frozen=True)
class Measure:
    """Something that may get better. `of(body, case)` returns a number."""
    name: str
    of: Callable
    better: str = "less"        # or "more"
    weight: float = 1.0

    def gain(self, old, new):
        """Relative improvement: +0.10 means ten per cent better."""
        change = old - new if self.better == "less" else new - old
        return change / abs(old) if old else change


@dataclass(frozen=True)
class Intent:
    purpose: str
    invariants: Tuple[Invariant, ...] = field(default_factory=tuple)
    measures: Tuple[Measure, ...] = field(default_factory=tuple)
