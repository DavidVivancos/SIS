"""Whom should we hire, if we do not know? Section 5.5.

Four blind makers work alone on the same problem. Then all of them share
one budget."""
import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from sine import INTENT, TAYLOR, Nudge, worst_error

from sis import Budget, Judge, Ledger, Loop, Portfolio, reason, total

MAKERS = [("bold", lambda: Nudge(-3, -1, 0.0)),        # big single moves
          ("careful", lambda: Nudge(-5, -3, 0.0)),     # small single moves
          ("bold team", lambda: Nudge(-3, -1, 1.0)),   # everything at once, big
          ("careful team", lambda: Nudge(-5, -3, 1.0))]


def race(maker, attempts=6000, purpose="race"):
    """Returns the worst error after every attempt, and the shares."""
    loop = Loop(Judge(INTENT), Budget(10 ** 9), lambda old, new: True,
                maker, TAYLOR, Ledger())
    loop.ledger.remember("z", "-", "-", 0, 0, purpose)      # a different future
    errors, shares, now = [], [], worst_error(TAYLOR)
    for _ in range(attempts):
        loop.cycle()
        after = worst_error(loop.body)
        if isinstance(maker, Portfolio):
            maker.reward(math.log(now / after), 1)
            shares.append(maker.share())
        now = after
        errors.append(now)
    return errors, shares


if __name__ == "__main__":
    runs = 12
    print("worst error after      200      1000      6000 attempts "
          f"(typical of {runs} runs)")
    teams = MAKERS + [("the portfolio", lambda: Portfolio(
        [make() for _, make in MAKERS]))]
    for name, make in teams:
        tries = [race(make(), purpose=f"race {r}")[0] for r in range(runs)]
        typical = [math.exp(total(math.log(t[i]) for t in tries) / runs)
                   for i in (199, 999, 5999)]
        print(f"{name:15s}  " + "  ".join(f"{e:.6f}" for e in typical))
    reason("5.5")
