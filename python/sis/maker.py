"""Makers: anything that proposes. The loop never needs to trust them."""
import json
import subprocess

from .rng import total


class Maker:
    """Two movements of the loop live here: suppose and build."""
    cost = 1

    def suppose(self, body, aim, rng):
        raise NotImplementedError

    def build(self, body, idea):
        raise NotImplementedError


class CommandMaker(Maker):
    """Hires any external program as the maker: a search tool, a compiler,
    a language model, a colleague behind a script, or whatever comes next.

    The program receives one JSON object on its standard input,
        {"body": ..., "aim": ..., "seed": ...}
    and answers with one JSON object on its standard output,
        {"child": ..., "why": ..., "cost": ...}
    """

    def __init__(self, command, timeout=600):
        self.command = command
        self.timeout = timeout

    def suppose(self, body, aim, rng):
        question = {"body": body, "aim": aim, "seed": rng.next()}
        try:
            reply = subprocess.run(
                self.command, input=json.dumps(question), text=True,
                capture_output=True, timeout=self.timeout)
            self.answer = dict(json.loads(reply.stdout))
            self.cost = max(1, int(self.answer.get("cost", 1)))
        except Exception:                # late, broken, lying or gone
            self.answer = {"why": "the maker gave no answer"}
            self.cost = 1
        return self.answer.get("why", "")

    def build(self, body, idea):
        return self.answer.get("child", body)


class Portfolio(Maker):
    """Many makers, one budget. Each one is hired in proportion to what it
    has earned per unit spent, and nobody is ever fired completely."""

    def __init__(self, makers, curiosity=0.1):
        self.makers = makers
        self.curiosity = curiosity
        self.earned = [1.0] * len(makers)
        self.spent = [1.0] * len(makers)
        self.now = 0

    def share(self):
        worth = [e / s for e, s in zip(self.earned, self.spent)]
        n, whole = len(worth), total(worth)
        return [self.curiosity / n + (1 - self.curiosity) * w / whole
                for w in worth]

    def suppose(self, body, aim, rng):
        ticket, self.now = rng.unit(), 0
        for i, share in enumerate(self.share()):
            ticket -= share
            self.now = i
            if ticket < 0:
                break
        maker = self.makers[self.now]
        idea = maker.suppose(body, aim, rng)
        self.cost = maker.cost
        return idea

    def build(self, body, idea):
        return self.makers[self.now].build(body, idea)

    def reward(self, gain, cost, memory=0.98):
        """Old success fades, so a maker has to keep earning its place."""
        self.earned = [e * memory for e in self.earned]
        self.spent = [max(s * memory, 1.0) for s in self.spent]
        self.earned[self.now] += max(gain, 0.0)
        self.spent[self.now] += cost
