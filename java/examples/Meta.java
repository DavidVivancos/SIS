package examples;

import static sis.Text.fixed;
import static sis.Text.print;
import static sis.Text.signed;

import java.util.List;
import java.util.function.DoubleUnaryOperator;
import sis.*;

/**
 * What does it cost to improve the improver? Section 10.3.
 *
 * The body of the outer loop is the maker of the inner one: three numbers that
 * say how it chooses its steps. Then we try both makers on problems that
 * neither loop has seen.
 */
public class Meta {
    /** A function and its textbook start. */
    record Problem(DoubleUnaryOperator f, double... start) {}

    static final List<Problem> STUDY = List.of(
            new Problem(StrictMath::sin, 0, 1, 0, -1.0 / 6),
            new Problem(x -> StrictMath.exp(-x), 1, -1, 1.0 / 2, -1.0 / 6),
            new Problem(x -> StrictMath.log(1 + x), 0, 1, -1.0 / 2, 1.0 / 3),
            new Problem(x -> Math.sqrt(1 + x), 1, 1.0 / 2, -1.0 / 8, 1.0 / 16));
    static final List<Problem> UNSEEN = List.of(
            new Problem(StrictMath::cos, 1, 0, -1.0 / 2, 0),
            new Problem(x -> 1 / (1 + x), 1, -1, 1, -1),
            new Problem(StrictMath::atan, 0, 1, 0, -1.0 / 3),
            new Problem(x -> StrictMath.exp(-x * x), 1, 0, -1, 0));

    static final int ATTEMPTS = 250;
    /** Smallest step, largest step (powers of ten), how often to move together. */
    static final double[] ORIGINAL = {-6, -1, 0.5};

    static double error(double[] c, double[] x, double[] y) {
        double worst = 0;
        for (int i = 0; i < x.length; i++)
            worst = Math.max(worst,
                    Math.abs(((c[3] * x[i] + c[2]) * x[i] + c[1]) * x[i] + c[0] - y[i]));
        return worst;
    }

    /** Run the inner loop; return the logarithm of the error after each try. */
    static double[] inner(double[] maker, Problem problem, long seed) {
        double low = maker[0], high = maker[1], together = maker[2];
        double[] x = new double[41], y = new double[41], body = problem.start();
        for (int i = 0; i <= 40; i++) {
            x[i] = i / 40.0;
            y[i] = problem.f().applyAsDouble(x[i]);
        }
        var rng = new Rng(seed);
        double best = error(body, x, y);
        var trail = new double[ATTEMPTS];
        for (int n = 0; n < ATTEMPTS; n++) {
            double size = StrictMath.pow(10, low + (high - low) * rng.unit());
            int one = rng.unit() < together ? -1 : rng.below(4);
            double[] child = body.clone();
            for (int i = 0; i < 4; i++) if (one == -1 || one == i) child[i] += size * rng.normal();
            double e = error(child, x, y);
            if (e < best) {
                body = child;
                best = e;
            }
            trail[n] = StrictMath.log10(best);
        }
        return trail;
    }

    /** Changes how the inner maker chooses its steps, blindly. */
    static class Retune implements Maker<double[]> {
        private static final double[] SIZES = {1, 0.5, 0.25};
        private final double[] by = new double[3];

        @Override
        public String suppose(double[] body, String aim, Rng rng) {
            int one = rng.unit() < 0.5 ? -1 : rng.below(3);
            for (int i = 0; i < 3; i++) by[i] = one == -1 || one == i ? rng.normal() * SIZES[i] : 0;
            return signed(by[0], 2) + " " + signed(by[1], 2) + " " + signed(by[2], 2);
        }

        @Override
        public double[] build(double[] body, String idea) {
            return new double[] {body[0] + by[0], body[1] + by[1], body[2] + by[2]};
        }
    }

    /** The typical trail of a maker, on some problems and always the same seeds. */
    static double[] typical(double[] maker, List<Problem> problems) {
        var mean = new double[ATTEMPTS];
        for (Problem problem : problems)
            for (int r = 0; r < 30; r++) {
                double[] trail = inner(maker, problem, 50000 + r);
                for (int i = 0; i < ATTEMPTS; i++) mean[i] += trail[i];
            }
        for (int i = 0; i < ATTEMPTS; i++) mean[i] /= problems.size() * 30;
        return mean;
    }

    static void compare(String title, double[] improved, List<Problem> problems) {
        double[] old = typical(ORIGINAL, problems), now = typical(improved, problems);
        double goal = old[ATTEMPTS - 1];
        int same = 0;
        while (same < ATTEMPTS && now[same] > goal) same++;
        print("%-10s  error after 250 attempts: %s -> %s;  "
                + "the old result is reached in %d attempts", title,
                fixed(StrictMath.pow(10, goal), 5),
                fixed(StrictMath.pow(10, now[ATTEMPTS - 1]), 5), same + 1);
    }

    public static void main(String[] args) {
        var intent = new Intent<double[]>("reach a smaller error with the same budget",
                List.of(new Invariant<>("a sensible maker",
                        b -> -9 < b[0] && b[0] < b[1] && b[1] < 0 && 0 <= b[2] && b[2] <= 1)),
                List.of(new Measure<>("error", (b, round) ->        // -3 is an error of 0.001
                        inner(b, STUDY.get(round % 4), 1000 + round)[ATTEMPTS - 1])));
        double[] improved = new Loop<>(new Judge<>(intent, 48, 1.0, 0), new Budget(100 * 50),
                (old, now) -> true, new Retune(), ORIGINAL, new Ledger()).run();
        print("original maker %s", Text.tuple(ORIGINAL));
        print("improved maker (%s, %s, %s)", fixed(improved[0], 2), fixed(improved[1], 2),
                fixed(improved[2], 2));
        compare("studied", improved, STUDY);
        compare("never seen", improved, UNSEEN);
        Book.reason("10.3");
    }
}
