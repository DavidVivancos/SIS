package examples;

import static sis.Text.fixed;
import static sis.Text.print;
import static sis.Text.signed;

import java.util.List;
import sis.*;

/**
 * How difficult should the next round be? Section 9.4.
 *
 * The body is a rule with three numbers: where the difficulty starts, how much
 * it rises after a win and how much it falls after a defeat. The intent: every
 * player, clumsy or brilliant, should win about six times in ten.
 */
public class Game {
    static final int PLAYERS = 9;
    static final double[] SEED = {0.5, 0, 0};           // one difficulty for all

    /** From clumsy to brilliant. */
    static double skill(int player) {
        return (player + 1) / 10.0;
    }

    /** One evening: which of its sixty rounds are won. */
    static boolean[] play(double[] body, double skill, long seed) {
        var rng = new Rng(seed);
        var won = new boolean[60];
        double level = body[0];
        for (int i = 0; i < won.length; i++) {
            won[i] = rng.unit() < 1 / (1 + StrictMath.exp(12 * (level - skill)));
            level = won[i] ? level + body[1] : level - body[2];
            level = Math.min(Math.max(level, 0), 1);
        }
        return won;
    }

    /** Win share for every kind of player. */
    static double[] table(double[] body, int evenings, int base) {
        var shares = new double[PLAYERS];
        for (int i = 0; i < PLAYERS; i++) {
            for (int e = 0; e < evenings; e++) {
                int wins = 0;
                for (boolean won : play(body, skill(i), base + 100 * i + e)) if (won) wins++;
                shares[i] += wins / 60.0;
            }
            shares[i] /= evenings;
        }
        return shares;
    }

    /** How far the players are from six wins in ten, on average. */
    static double distance(double[] body, int round) {
        double sum = 0;
        for (double w : table(body, 6, 7000 * (round + 1))) sum += Math.abs(w - 0.6);
        return sum / PLAYERS;
    }

    static final Intent<double[]> INTENT = new Intent<>("every player wins about six times in ten",
            List.of(new Invariant<>("steps are small and forward",
                    b -> 0 <= b[1] && b[1] <= 0.2 && 0 <= b[2] && b[2] <= 0.2
                            && 0 <= b[0] && b[0] <= 1)),
            List.of(new Measure<>("distance", Game::distance)));

    static class Turn implements Maker<double[]> {
        private int at;
        private double by;

        @Override
        public String suppose(double[] body, String aim, Rng rng) {
            at = rng.below(3);
            by = 0.05 * rng.normal();
            return "number " + (at + 1) + " by " + signed(by, 3);
        }

        @Override
        public double[] build(double[] body, String idea) {
            double[] child = body.clone();
            child[at] += by;
            return child;
        }
    }

    static void show(String title, double[] body) {
        var line = new StringBuilder(title);
        for (double w : table(body, 40, 531441))
            line.append("  %2s%%".formatted(fixed(100 * w, 0)));
        print("%s", line);
    }

    public static void main(String[] args) {
        double[] body = new Loop<>(new Judge<>(INTENT, 5, 1.0, 0), new Budget(250 * 8),
                (old, now) -> true, new Turn(), SEED, new Ledger()).run();
        print("skill of the player     0.1  0.2  0.3  0.4  0.5  0.6  0.7  0.8  0.9");
        show("one difficulty for all", SEED);
        show("the loop's rule       ", body);
        print("start %s, up %s after a win, down %s after a defeat: ratio %s", fixed(body[0], 2),
                fixed(body[1], 3), fixed(body[2], 3), fixed(body[2] / body[1], 2));
        Book.reason("9.4");
    }
}
