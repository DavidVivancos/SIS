package sis;

/**
 * The formulas of the book. What every letter means, where they come from and
 * what to do with the answer is in the section that each one names.
 */
public final class Theory {
    private Theory() {}

    /** The share of a bell curve that lies below x. */
    public static double below(double x) {
        if (Math.abs(x) > 12) return x < 0 ? 0 : 1;
        double sum = x, term = x, before = 0;
        for (int i = 3; sum != before; i += 2) {
            before = sum;
            sum += term *= x * x / i;
        }
        return 0.5 + sum * StrictMath.exp(-x * x / 2) / Math.sqrt(2 * Math.PI);
    }

    /** The x that has this share of a bell curve below it. */
    public static double place(double share) {
        double low = -12, high = 12;
        for (int i = 0; i < 100; i++) {
            double middle = (low + high) / 2;
            if (below(middle) < share) low = middle;
            else high = middle;
        }
        return high;
    }

    /** V. Section 4.6. */
    public static double viability(double p, double a, double b, double g, double l) {
        return p * (1 - b) * g / ((1 - p) * a * l);
    }

    /** p*. Section 4.6. */
    public static double crossover(double a, double b, double g, double l) {
        return a * l / ((1 - b) * g + a * l);
    }

    /** R. Section 6.4. */
    public static double returns(double p, double a, double b, double g, double l,
                                 double uses, double value, double cost) {
        return (p * (1 - b) * g - (1 - p) * a * l) * uses * value / cost;
    }

    /** Lines to change at once. Section 5.4. */
    public static double bestStep(double error) {
        return -1 / StrictMath.log(1 - error);
    }

    /** Observations of each body. Section 4.5. */
    public static double testsNeeded(double noise, double gain, double a, double b) {
        return Math.ceil(2 * StrictMath.pow((place(1 - a) + place(1 - b)) * noise / gain, 2));
    }

    /** Uses until an improvement has paid for itself. Section 6.3. */
    public static double payback(double cost, double saving) {
        return cost / saving;
    }

    /** Levels of 64 cells of 4 KB in a body of this many bytes. Section 8.2. */
    public static int depth(double size) {
        int levels = 0;
        for (double cell = 4096; cell < size; cell *= 64) levels++;
        return levels;
    }

    /** What a clean record promises. Section 9.8. */
    public static double failureBound(double clean, double confidence) {
        return -StrictMath.log(1 - confidence) / clean;
    }
}
