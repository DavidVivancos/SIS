"""How does this method improve itself? Section 10.9.

The method is a body too. Its intent is method/intent.txt, and whatever is
tried with it leaves one line in method/ledger, accepted or not. Its text is
the reference of the book: Appendix A on paper, and a file for the subscribers
of artificiology.com. If you have the file, put it beside the README.

    python examples/method.py                     is everything in order?
    python examples/method.py yes 0.05 "why"      the text got better: keep it
    python examples/method.py no 0 "why"          it did not: go back

The maker is whoever edits the text. The judge is a person, except for what
a machine can check."""
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).resolve()
sys.path.insert(0, str(HERE.parents[1]))
from sis import Ledger, name, reason


class Method:
    def __init__(self, root=HERE.parents[2]):
        self.home = root / "method"
        self.spec = next(root.glob("*SPEC.md"), None)       # the text, if we have it
        self.ledger = Ledger(self.home / "ledger")
        if self.spec is None:
            return
        if not len(self.ledger):
            self.ledger.remember("=", "-" * 12, name(self.text()), 0, 0,
                                 self.purpose())
        if self.check():
            self.keep("shelf")

    def text(self):
        return self.spec.read_text("utf-8")

    def purpose(self):
        intent = (self.home / "intent.txt").read_text("utf-8")
        return " ".join(intent.split("NEVER")[0].split()[1:])

    def shelf(self, which):
        place = self.home / "shelf" / which
        return place.read_text("utf-8") if place.exists() else None

    def keep(self, place):
        copy = self.home / place / name(self.text())
        copy.parent.mkdir(exist_ok=True)
        copy.write_text(self.text(), "utf-8")

    def broken(self):
        """The part of the intent that a machine can check."""
        if len(re.findall(r"^[IVX]+\. \*\*", self.text(), re.M)) != 10:
            return "ten laws"
        first = self.shelf(next(self.ledger.entries())["child"])
        if first and len(self.text().split()) > 1.05 * len(first.split()):
            return "keep length"
        return None

    def decide(self, yes, gain, why):
        parent, child = self.ledger.current(), name(self.text())
        if child == parent:
            return "nothing has changed"
        if self.shelf(parent) is None:
            return f"there is no way back: show me {parent} once, before editing it"
        rule = self.broken()
        mark = "!" if rule else "+" if yes else "-"
        self.keep("shelf" if mark == "+" else "refused")
        if mark != "+":
            self.spec.write_text(self.shelf(parent), "utf-8")   # go back
        return self.ledger.remember(mark, parent, child, gain, 1,
                                    f"{why} (broke: {rule})" if rule else why)

    def check(self):
        """Is this text the body that the ledger knows?"""
        return name(self.text()) == self.ledger.current()


if __name__ == "__main__":
    method = Method()
    if method.spec and sys.argv[1:2] in (["yes"], ["no"]):
        print(method.decide(sys.argv[1] == "yes", float(sys.argv[2]),
                            sys.argv[3]))
    print("\n".join(method.ledger.lines))
    if method.spec is None:
        print(f"the text {method.ledger.current()} is not here: "
              "it is Appendix A of the book")
    else:
        print("in order" if method.check() else
              "the text has changed and the ledger does not know it")
    reason("10.9")
