package sis;

import java.util.List;

/** SplitMix64: the same numbers in every language, for ever. */
public final class Rng {
    private long state;

    public Rng(long seed) {
        state = seed;
    }

    public long next() {
        state += 0x9E3779B97F4A7C15L;
        long z = state;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** A whole number from 0 to n - 1. */
    public int below(int n) {
        return (int) Long.remainderUnsigned(next(), n);
    }

    /** A number in [0, 1). */
    public double unit() {
        return (next() >>> 11) / (double) (1L << 53);
    }

    public <T> T pick(List<T> items) {
        return items.get(below(items.size()));
    }

    /** Sum of twelve uniforms: plain, portable, good enough. */
    public double normal() {
        double sum = 0;
        for (int i = 0; i < 12; i++) sum += unit();
        return sum - 6;
    }
}
