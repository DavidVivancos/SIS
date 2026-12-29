"""Read a ledger, check every link and say what it contains.

    python -m sis state/ledger"""
import sys

from .ledger import Ledger


def report(path):
    entries = list(Ledger(path).entries())          # a broken chain stops here
    spent = sum(e["cost"] for e in entries)
    print(f"{len(entries)} entries, chain intact, {spent} units spent")
    for mark in "+-!<z=":
        count = sum(e["mark"] == mark for e in entries)
        if count:
            print(f"   {mark} {count:3d}")


if __name__ == "__main__":
    report(sys.argv[1])
