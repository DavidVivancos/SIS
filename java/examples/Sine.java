package examples;

import static sis.Text.fixed;
import static sis.Text.powers;
import static sis.Text.print;

import java.util.List;
import sis.*;

/**
 * Can it find an answer that nobody has given it? Section 2.7.
 *
 * A sine for a machine that has none: three coefficients, four multiplications.
 */
public class Sine {
    static final double[] TAYLOR = {1.0, -1.0 / 6, 1.0 / 120};      // what the textbook says
    static final double[] X = new double[257], Y = new double[257]; // 0 to 90 degrees

    static {
        for (int i = 0; i < 257; i++) {
            X[i] = i * Math.PI / 512;
            Y[i] = StrictMath.sin(X[i]);
        }
    }

    static double worstError(double[] c) {
        double worst = 0;
        for (int i = 0; i < 257; i++) {
            double x = X[i], x2 = x * x;
            worst = Math.max(worst, Math.abs(x * (c[0] + x2 * (c[1] + x2 * c[2])) - Y[i]));
        }
        return worst;
    }

    static final Intent<double[]> INTENT = new Intent<>(
            "sine from 0 to 90 degrees in four multiplications",
            List.of(new Invariant<>("three coefficients", c -> c.length == 3),
                    new Invariant<>("no wild numbers", c ->
                            Math.abs(c[0]) < 2 && Math.abs(c[1]) < 2 && Math.abs(c[2]) < 2)),
            List.of(new Measure<>("worst error", (c, round) -> worstError(c))));

    /** Moves one coefficient, or all of them together, by a blind amount. */
    static class Nudge implements Maker<double[]> {
        private final double low, high, together;
        private final double[] move = new double[3];

        Nudge(double low, double high, double together) {
            this.low = low;
            this.high = high;
            this.together = together;
        }

        @Override
        public String suppose(double[] body, String aim, Rng rng) {
            double size = StrictMath.pow(10, low + (high - low) * rng.unit());
            int one = rng.below(3);
            boolean all = rng.unit() < together;
            for (int i = 0; i < 3; i++) move[i] = all || i == one ? size * rng.normal() : 0;
            return "nudge " + powers(move[0]) + " " + powers(move[1]) + " " + powers(move[2]);
        }

        @Override
        public double[] build(double[] body, String idea) {
            return new double[] {body[0] + move[0], body[1] + move[1], body[2] + move[2]};
        }
    }

    static Loop<double[]> run(int cycles) {
        var loop = new Loop<>(new Judge<>(INTENT), new Budget(cycles * 4L), (old, now) -> true,
                new Nudge(-6, -1, 0.5), TAYLOR, new Ledger());
        loop.run();
        return loop;
    }

    static void show(String title, double[] c) {
        print("%s   %s   (%s, %s, %s)", title, fixed(worstError(c), 6), fixed(c[0], 7),
                fixed(c[1], 7), fixed(c[2], 7));
    }

    public static void main(String[] args) {
        var loop = run(20000);
        show("textbook", TAYLOR);
        show("the loop", loop.body);
        print("%d improvements in %d attempts, %s times better",
                loop.ledger.entries().stream().filter(e -> e.mark() == '+').count(),
                loop.ledger.lines.size() - 1,
                fixed(worstError(TAYLOR) / worstError(loop.body), 0));
        Book.reason("2.7");
    }
}
