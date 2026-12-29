package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import sis.Book;
import sis.Rng;

/**
 * What should I do with my neighbor's discovery? Section 7.7.
 *
 * Twenty copies of the same software live in twenty similar worlds. When one
 * of them finds an improvement it pins the news on a board. The others can
 * ignore it, copy it, or judge it at home.
 */
public class Osmosis {
    static final int SIZE = 12, HOMES = 20, TURNS = 400;

    static double error(double[] body, double[] world) {
        double sum = 0;
        for (int i = 0; i < SIZE; i++) sum += Math.abs(body[i] - world[i]);
        return sum / SIZE;
    }

    /** Each home may judge one idea per turn. Mean error after every turn. */
    static double[] experiment(String policy, long seed) {
        var rng = new Rng(seed);
        var common = new double[SIZE];                          // what they share
        for (int i = 0; i < SIZE; i++) common[i] = rng.normal();
        var worlds = new double[HOMES][SIZE];                   // and what they do not
        for (double[] world : worlds)
            for (int i = 0; i < SIZE; i++) world[i] = common[i] + 0.3 * rng.normal();
        var bodies = new double[HOMES][SIZE];
        var board = new Double[SIZE];                           // the latest news
        List<Set<Double>> heard = new ArrayList<>();            // nothing is tried twice
        for (int home = 0; home < HOMES; home++) heard.add(new HashSet<>());
        var trail = new double[TURNS];
        for (int turn = 0; turn < TURNS; turn++) {
            for (int home = 0; home < HOMES; home++) {
                int at = rng.below(SIZE);
                double value = bodies[home][at] + 0.3 * rng.normal();       // my own idea
                if (policy.equals("osmosis") && rng.unit() < 0.5 && board[at] != null
                        && heard.get(home).add(board[at])) value = board[at];   // a neighbor's
                double[] child = bodies[home].clone();
                child[at] = value;
                if (error(child, worlds[home]) < error(bodies[home], worlds[home])) {
                    bodies[home] = child;
                    board[at] = value;
                    if (policy.equals("copy"))                  // it worked there!
                        for (double[] body : bodies) body[at] = value;
                }
            }
            double sum = 0;
            for (int home = 0; home < HOMES; home++) sum += error(bodies[home], worlds[home]);
            trail[turn] = sum / HOMES;
        }
        return trail;
    }

    /** The first turn with an error of 0.05 or less, or 0 if there is none. */
    static int turnsUntil(double[] trail) {
        for (int i = 0; i < trail.length; i++) if (trail[i] <= 0.05) return i + 1;
        return 0;
    }

    static double average(String policy) {
        double sum = 0;
        for (int seed = 1; seed <= 20; seed++) sum += turnsUntil(experiment(policy, seed));
        return sum / 20;
    }

    public static void main(String[] args) {
        print("error after judging       25      100      400 ideas   ideas until 0.05");
        for (String policy : new String[] {"alone", "copy", "osmosis"}) {
            double[] trail = experiment(policy, 1);
            int turns = turnsUntil(trail);
            print("%-20s  %s  %s  %s          %s", policy, fixed(trail[24], 4), fixed(trail[99], 4),
                    fixed(trail[399], 4), turns > 0 ? turns : "never");
        }
        print("twenty other histories: alone %s ideas, osmosis %s", fixed(average("alone"), 0),
                fixed(average("osmosis"), 0));
        Book.reason("7.7");
    }
}
