package sis;

/** Something that may get better. */
public record Measure<B>(String name, Of<B> of, double weight, boolean more) {

    /** What a body is worth in one round of the trial. */
    @FunctionalInterface
    public interface Of<B> {
        double value(B body, int round);
    }

    /** Less is better, unless you say `more`. */
    public Measure(String name, Of<B> of) {
        this(name, of, 1, false);
    }

    public Measure(String name, Of<B> of, double weight) {
        this(name, of, weight, false);
    }

    /** Relative improvement: +0.10 means ten per cent better. */
    public double gain(double old, double now) {
        double change = more ? now - old : old - now;
        return old != 0 ? change / Math.abs(old) : change;
    }
}
