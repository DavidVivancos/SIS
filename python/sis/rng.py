"""SplitMix64: the same numbers in every language, for ever."""

MASK = (1 << 64) - 1


def total(values):
    """Add numbers one after another, in the plainest way there is.

    The built-in sum() became more precise in one version of Python, and with
    that its last digit changed. A ledger must be replayed by all of them."""
    result = 0.0
    for value in values:
        result += value
    return result


class Rng:
    def __init__(self, seed):
        self.state = seed & MASK

    def next(self):
        self.state = (self.state + 0x9E3779B97F4A7C15) & MASK
        z = self.state
        z = ((z ^ (z >> 30)) * 0xBF58476D1CE4E5B9) & MASK
        z = ((z ^ (z >> 27)) * 0x94D049BB133111EB) & MASK
        return z ^ (z >> 31)

    def below(self, n):
        """A whole number from 0 to n - 1."""
        return self.next() % n

    def unit(self):
        """A number in [0, 1)."""
        return (self.next() >> 11) / (1 << 53)

    def pick(self, items):
        return items[self.below(len(items))]

    def normal(self):
        """Sum of twelve uniforms: plain, portable, good enough."""
        return total(self.unit() for _ in range(12)) - 6.0
