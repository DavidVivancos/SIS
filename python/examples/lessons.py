"""What do twenty thousand lines have to say? Section 7.5.

The ledger of sine.py, read by the size of each jump."""
import pathlib
import sys
from math import floor, log10

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from sine import run

from sis import reason


def lessons(ledger, since=0):
    """Attempts and successes for every size of jump."""
    table = {}
    for entry in ledger.entries():
        if entry["mark"] not in "+-!" or entry["n"] <= since:
            continue
        jump = max(abs(float(m)) for m in entry["why"].split()[1:])
        size = floor(log10(jump))
        tried, won = table.get(size, (0, 0))
        table[size] = tried + 1, won + (entry["mark"] == "+")
    return table


if __name__ == "__main__":
    ledger = run()[0].ledger
    first, later = lessons(ledger), lessons(ledger, since=2000)
    print("size of the jump      all 20,000 attempts    after attempt 2,000")
    for size in sorted(first, reverse=True):
        (n, won), (m, late) = first[size], later.get(size, (0, 0))
        print(f"about 1e{size:+03d}          {won:4d} of {n:5d}"
              f"           {late:4d} of {m:5d}")
    reason("7.5")
