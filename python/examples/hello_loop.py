"""Can a life continue in another language? Section 2.6.

    python examples/hello_loop.py state 400

The state is two plain files, `body` and `ledger`. Stop it, start it again,
or let the Rust version go on from there, and compare."""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import (Budget, Intent, Invariant, Judge, Ledger, Loop, Maker,
                 Measure, reason)

WANT = "hello, world"
ABC = " ,abcdefghijklmnopqrstuvwxyz"
SEED = "zqjx mwvkp f"


def misses(text, case=0):
    return sum(a != b for a, b in zip(text, WANT))


INTENT = Intent(
    purpose="say hello",
    invariants=(
        Invariant("twelve letters", lambda t: len(t) == 12),
        Invariant("only the alphabet", lambda t: set(t) <= set(ABC)),
    ),
    measures=(Measure("misses", misses),),
)


class OneLetter(Maker):
    """Blind: it knows the alphabet and nothing else."""

    def suppose(self, body, aim, rng):
        self.at, self.letter = rng.below(len(body)), ABC[rng.below(len(ABC))]
        return f"{self.at}:{self.letter if self.letter != ' ' else '_'}"

    def build(self, body, idea):
        return body[:self.at] + self.letter + body[self.at + 1:]


class Remembering(OneLetter):
    """The same maker, but it never pays twice for the same mistake."""

    def __init__(self):
        self.refused = set()

    def suppose(self, body, aim, rng):
        while True:
            idea = super().suppose(body, aim, rng)
            if idea not in self.refused and body[self.at] != self.letter:
                self.refused.add(idea)
                return idea


def run(folder, cycles, maker=None):
    folder = pathlib.Path(folder)
    folder.mkdir(parents=True, exist_ok=True)
    place = folder / "body"
    body = place.read_text("utf-8") if place.exists() else SEED
    loop = Loop(judge=Judge(INTENT), budget=Budget(cycles * 4),
                boundary=lambda old, new: len(new) <= 64,
                maker=maker or OneLetter(), body=body,
                ledger=Ledger(folder / "ledger"))
    try:
        loop.run()
    finally:                                 # also when somebody stops it
        place.write_text(loop.body, "utf-8")
    return loop


if __name__ == "__main__":
    where = sys.argv[1] if len(sys.argv) > 1 else "state"
    cycles = int(sys.argv[2]) if len(sys.argv) > 2 else 400
    loop = run(where, cycles)
    print(f"{len(loop.ledger) - 1} attempts, {misses(loop.body)} misses: {loop.body}")
    reason("2.6")
