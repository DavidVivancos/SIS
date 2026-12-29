package sis;

/**
 * The judge: the only part of the loop that has to be trusted.
 *
 * @param trials how many paired observations to take of each measure
 * @param doubt  how many standard errors the gain must clear
 * @param least  the smallest gain worth having
 */
public record Judge<B>(Intent<B> intent, int trials, double doubt, double least) {

    public Judge(Intent<B> intent) {
        this(intent, 1, 0, 0);
    }

    /** Compares a child with its parent, never with a wish. */
    public Proof challenge(B child, B parent) {
        long cost = 0;
        for (var rule : intent.invariants()) {          // what may never break
            cost++;
            if (!rule.holds().test(child)) return new Proof('!', 0, cost, "broke: " + rule.name());
        }
        var gains = new double[trials];
        double mean = 0, spread = 0, error = 0;
        for (int round = 0; round < trials; round++) {  // what may get better
            cost++;
            for (var m : intent.measures()) {
                double old = m.of().value(parent, round);
                double now = m.of().value(child, round);
                gains[round] += m.weight() * m.gain(old, now);
            }
            mean += gains[round];
        }
        mean /= trials;
        for (double g : gains) spread += (g - mean) * (g - mean);
        if (trials > 1) error = Math.sqrt(spread / (trials - 1) / trials);
        boolean sure = mean - doubt * error > least;    // when in doubt, keep
        return new Proof(sure ? '+' : '-', mean, cost, "");
    }
}
