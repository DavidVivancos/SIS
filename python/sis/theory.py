"""The formulas of the book. What every letter means, where they come from
and what to do with the answer is in the section that each one names."""
from math import ceil, log
from statistics import NormalDist


def viability(p, a, b, g, l):
    """V. Section 4.6."""
    return p * (1 - b) * g / ((1 - p) * a * l)


def crossover(a, b, g, l):
    """p*. Section 4.6."""
    return a * l / ((1 - b) * g + a * l)


def returns(p, a, b, g, l, uses, value, cost):
    """R. Section 6.4."""
    return (p * (1 - b) * g - (1 - p) * a * l) * uses * value / cost


def best_step(error):
    """Lines to change at once. Section 5.4."""
    return -1 / log(1 - error)


def tests_needed(noise, gain, a, b):
    """Observations of each body. Section 4.5."""
    z = NormalDist().inv_cdf
    return ceil(2 * ((z(1 - a) + z(1 - b)) * noise / gain) ** 2)


def payback(cost, saving):
    """Uses until an improvement has paid for itself. Section 6.3."""
    return cost / saving


def depth(size, cell=4096, branch=64):
    """Levels of cells in a body of this many bytes. Section 8.2."""
    levels = 0
    while cell < size:
        cell *= branch
        levels += 1
    return levels


def failure_bound(clean, confidence=0.95):
    """What a clean record promises. Section 9.8."""
    return -log(1 - confidence) / clean
