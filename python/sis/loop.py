"""The loop: seven movements, always in this order."""
from .judge import Proof
from .ledger import name
from .rng import Rng
from .shelf import Shelf


class Loop:
    """intent, judge, budget and boundary are given;
    the maker is hired; the body and the ledger are grown."""

    def __init__(self, judge, budget, boundary, maker, body, ledger,
                 sense=None, diagnose=None, shelf=None):
        self.judge = judge
        self.budget = budget
        self.boundary = boundary
        self.maker = maker
        self.ledger = ledger
        self.sense = sense or (lambda body: None)
        self.diagnose = diagnose or (lambda facts, ledger, rng: None)
        self.shelf = shelf or Shelf()
        self.body = self.shelf.keep(body)
        if not len(ledger):
            ledger.remember("=", "-" * 12, name(body), 0.0, 0,
                            judge.intent.purpose)
        elif ledger.current() != name(body):         # somebody touched it
            raise ValueError("this is not the body that the ledger knows")

    def cycle(self):
        """One turn. Returns False when it is time to rest."""
        if not self.budget.allows():
            return False                                 # stasis
        rng = Rng(self.ledger.seed())
        facts = self.sense(self.body)                    # 1 sense
        aim = self.diagnose(facts, self.ledger, rng)     # 2 diagnose
        idea = self.maker.suppose(self.body, aim, rng)   # 3 suppose
        child = self.maker.build(self.body, idea)        # 4 build
        if self.boundary(self.body, child):
            proof = self.judge.challenge(child, self.body)  # 5
        else:
            proof = Proof("!", 0.0, 0, "left the boundary")
        parent = self.body
        if proof.accepted:                               # 6 decide
            self.body = self.shelf.keep(child)
        cost = self.maker.cost + proof.cost
        self.budget.spend(cost)
        self.ledger.remember(proof.mark, name(parent), name(child),
                             proof.gain, cost,
                             f"{idea} {proof.why}")      # 7 remember
        return True

    def run(self):
        while self.cycle():
            pass
        return self.body

    def back(self, why):
        """The way back: return to the parent of the current body."""
        here = name(self.body)
        for entry in reversed(list(self.ledger.entries())):
            if entry["mark"] == "+" and entry["child"] == here:
                parent = self.shelf.fetch(entry["parent"])
                if parent is None:
                    return False                         # it was not kept
                self.budget.spend(1)                     # from the reserve
                self.ledger.remember("<", here, entry["parent"],
                                     -entry["gain"], 1, why)
                self.body = parent
                return True
        return False                                     # born this way
