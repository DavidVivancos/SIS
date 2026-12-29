package examples;

import static examples.Game.INTENT;
import static examples.Game.SEED;
import static sis.Text.print;

import java.util.ArrayList;
import java.util.List;
import sis.*;

/**
 * What if a never is false on the first day? Section 3.3.
 *
 * The game of Game.java, with one more wish: that no player ever loses seven
 * times in a row. First we write it as a never, then as something to improve.
 */
public class Wall {
    /** The longest run of defeats of any player in a few evenings. */
    static int losingStreak(double[] body, int round) {
        int worst = 0;
        for (int i = 0; i < Game.PLAYERS; i++)
            for (int evening = 0; evening < 6; evening++) {
                int run = 0;
                for (boolean won : Game.play(body, Game.skill(i),
                        5000 + 100 * i + evening + 1000 * round)) {
                    run = won ? 0 : run + 1;
                    worst = Math.max(worst, run);
                }
            }
        return worst;
    }

    static final Invariant<double[]> NEVER = new Invariant<>("nobody loses seven times in a row",
            body -> losingStreak(body, 0) < 7);
    static final Measure<double[]> BETTER =
            new Measure<>("losing streak", Wall::losingStreak, 0.5);

    static void run(String title, List<Invariant<double[]>> nevers,
                    List<Measure<double[]>> betters) {
        var invariants = new ArrayList<>(INTENT.invariants());
        var measures = new ArrayList<>(INTENT.measures());
        invariants.addAll(nevers);
        measures.addAll(betters);
        var loop = new Loop<>(
                new Judge<>(new Intent<>(INTENT.purpose(), invariants, measures), 5, 1.0, 0),
                new Budget(500 * 8), (old, now) -> true, new Game.Turn(), SEED, new Ledger());
        loop.run();
        print("%s: %2d accepted of %d attempts, longest losing streak %d", title,
                loop.ledger.entries().stream().filter(e -> e.mark() == '+').count(),
                loop.ledger.lines.size() - 1, losingStreak(loop.body, 0));
    }

    public static void main(String[] args) {
        print("longest losing streak on the first day: %d", losingStreak(SEED, 0));
        run("as a never ", List.of(NEVER), List.of());
        run("as a better", List.of(), List.of(BETTER));
        Book.reason("3.3");
    }
}
