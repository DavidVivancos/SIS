"""How much progress does a judge see in nothing? Section 4.5.

We ask it to compare a body with itself, a thousand times."""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import Intent, Judge, Measure, Rng, reason

TIME, WOBBLE = 100.0, 10.0          # milliseconds: a 10% tremor in every run


def experiment(trials, doubt, cycles=1000, seed=1):
    """Returns (false accepts, the speed that the ledger claims)."""
    rng = Rng(seed)
    clock = Measure("time", lambda body, case: TIME + WOBBLE * rng.normal())
    judge = Judge(Intent("the same thing, faster", (), (clock,)), trials, doubt)
    accepted, claimed = 0, 1.0
    for _ in range(cycles):
        proof = judge.challenge("the same body", "the same body")
        if proof.accepted:
            accepted += 1
            claimed *= 1 / (1 - proof.gain)
    return accepted, claimed


if __name__ == "__main__":
    print("trials  doubt  accepted of 1000  the ledger claims")
    for trials, doubt in ((1, 0), (10, 0), (10, 2), (30, 3)):
        accepted, claimed = experiment(trials, doubt)
        print(f"{trials:6d}  {doubt:5d}  {accepted:16d}  {claimed:,.1f} times faster")
    reason("4.5")
