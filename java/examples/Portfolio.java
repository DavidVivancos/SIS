package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import examples.Sine.Nudge;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;
import sis.*;

/**
 * Whom should we hire, if we do not know? Section 5.5.
 *
 * Four blind makers work alone on the same problem. Then all of them share
 * one budget.
 */
public class Portfolio {
    static final int RUNS = 12;

    /** The worst error after every attempt. */
    static double[] race(Maker<double[]> maker, String purpose) {
        var loop = new Loop<>(new Judge<>(Sine.INTENT), new Budget(1_000_000_000),
                (old, now) -> true, maker, Sine.TAYLOR, new Ledger());
        loop.ledger.remember('z', "-", "-", 0, 0, purpose);     // a different future
        var errors = new double[6000];
        double now = Sine.worstError(loop.body);
        for (int n = 0; n < errors.length; n++) {
            loop.cycle();
            double after = Sine.worstError(loop.body);
            if (maker instanceof sis.Portfolio<double[]> team)
                team.reward(StrictMath.log(now / after), 1);
            errors[n] = now = after;
        }
        return errors;
    }

    public static void main(String[] args) {
        var makers = new LinkedHashMap<String, Supplier<Maker<double[]>>>();
        makers.put("bold", () -> new Nudge(-3, -1, 0));             // big single moves
        makers.put("careful", () -> new Nudge(-5, -3, 0));          // small single moves
        makers.put("bold team", () -> new Nudge(-3, -1, 1));        // everything at once, big
        makers.put("careful team", () -> new Nudge(-5, -3, 1));
        var alone = List.copyOf(makers.values());
        makers.put("the portfolio", () ->
                new sis.Portfolio<>(alone.stream().map(Supplier::get).toList()));

        print("worst error after      200      1000      6000 attempts (typical of %d runs)", RUNS);
        makers.forEach((title, hire) -> {
            var sum = new double[3];
            for (int r = 0; r < RUNS; r++) {
                double[] errors = race(hire.get(), "race " + r);
                sum[0] += StrictMath.log(errors[199]);
                sum[1] += StrictMath.log(errors[999]);
                sum[2] += StrictMath.log(errors[5999]);
            }
            for (int i = 0; i < 3; i++) sum[i] = StrictMath.exp(sum[i] / RUNS);
            print("%-15s  %s  %s  %s", title, fixed(sum[0], 6), fixed(sum[1], 6),
                    fixed(sum[2], 6));
        });
        Book.reason("5.5");
    }
}
