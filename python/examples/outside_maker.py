"""How do I connect a maker of my own? Section 5.1.

Any program that reads one JSON object and writes another can be a maker.
Replace the body of `propose` with a call to the best mind of your own time.
Nothing else has to change.

    python examples/outside_maker.py demo"""
import json
import pathlib
import random
import sys

ABC = " ,abcdefghijklmnopqrstuvwxyz"


def propose(body, aim, seed):
    dice = random.Random(seed)
    at, letter = dice.randrange(len(body)), dice.choice(ABC)
    return dict(child=body[:at] + letter + body[at + 1:],
                why=f"put {letter!r} in place {at}", cost=1)


def demo(cycles=300):
    sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
    sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
    from hello_loop import INTENT, SEED

    from sis import Budget, CommandMaker, Judge, Ledger, Loop, reason
    maker = CommandMaker([sys.executable, __file__], timeout=20)
    loop = Loop(Judge(INTENT), Budget(cycles * 4),
                lambda old, new: len(new) <= 64, maker, SEED, Ledger())
    print(f"{SEED}  ->  {loop.run()}")
    print(f"{cycles} answers from outside, last line of the ledger:")
    print(loop.ledger.lines[-1])
    reason("5.1")


if __name__ == "__main__":
    if sys.argv[1:] == ["demo"]:
        demo()
    else:
        question = json.load(sys.stdin)
        json.dump(propose(**question), sys.stdout)
