"""What should I do with my neighbor's discovery? Section 7.7.

Twenty copies of the same software live in twenty similar worlds. When one
of them finds an improvement it pins the news on a board. The others can
ignore it, copy it, or judge it at home."""
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import Rng, reason, total

SIZE, HOMES = 12, 20


def error(body, world):
    return total(abs(b - w) for b, w in zip(body, world)) / SIZE


def with_change(body, at, value):
    return body[:at] + [value] + body[at + 1:]


def experiment(policy, judgements=400, seed=1):
    """Each home may judge one idea per turn. Mean error after every turn."""
    rng = Rng(seed)
    common = [rng.normal() for _ in range(SIZE)]         # what they share
    worlds = [[c + 0.3 * rng.normal() for c in common]   # and what they do not
              for _ in range(HOMES)]
    bodies = [[0.0] * SIZE for _ in range(HOMES)]
    board, trail = [None] * SIZE, []                     # the latest news
    heard = [set() for _ in range(HOMES)]                # nothing is tried twice
    for _ in range(judgements):
        for home in range(HOMES):
            at = rng.below(SIZE)
            value = bodies[home][at] + 0.3 * rng.normal()        # my own idea
            if (policy == "osmosis" and rng.unit() < 0.5
                    and board[at] not in heard[home] | {None}):
                value = board[at]                                # a neighbor's
                heard[home].add(value)
            child = with_change(bodies[home], at, value)
            if error(child, worlds[home]) < error(bodies[home], worlds[home]):
                bodies[home], board[at] = child, value
                if policy == "copy":                             # it worked there!
                    bodies = [with_change(b, at, value) for b in bodies]
        trail.append(total(map(error, bodies, worlds)) / HOMES)
    return trail


def turns_until(trail, goal):
    return next((i + 1 for i, e in enumerate(trail) if e <= goal), None)


if __name__ == "__main__":
    print("error after judging       25      100      400 ideas   "
          "ideas until 0.05")
    for policy in ("alone", "copy", "osmosis"):
        trail = experiment(policy)
        print(f"{policy:20s}  "
              + "  ".join(f"{trail[i - 1]:.4f}" for i in (25, 100, 400))
              + f"          {turns_until(trail, 0.05) or 'never'}")
    alone, osmosis = (sum(turns_until(experiment(policy, seed=s), 0.05)
                          for s in range(1, 21)) / 20
                      for policy in ("alone", "osmosis"))
    print(f"twenty other histories: alone {alone:.0f} ideas, "
          f"osmosis {osmosis:.0f}")
    reason("7.7")
