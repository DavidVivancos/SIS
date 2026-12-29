package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import java.util.ArrayDeque;
import sis.Book;
import sis.Rng;

/**
 * When should a loop sleep? Section 6.5.
 *
 * Every day the software earns in proportion to its quality. Every cycle costs.
 * From time to time the world changes. Three owners run the same loop.
 */
public class Metabolism {
    static final int DAYS = 4000;
    static final double WORTH = 10;         // what perfect software earns in a day
    static final double COST = 6;           // what one cycle of the loop costs
    static final double GAIN = 0.02;        // what a real improvement adds

    static void experiment(String policy) {
        Rng world = new Rng(4), luck = new Rng(104);
        double quality = 0.5, balance = 0, best = quality, sum = 0;
        boolean awake = !policy.equals("never");
        int busy = 0, slept = 0;
        var recent = new ArrayDeque<Boolean>();
        for (int day = 0; day < DAYS; day++) {
            if (world.unit() < 1.0 / 500)                       // the world changes
                quality = Math.max(quality - 0.15 - 0.2 * world.unit(), 0.05);
            if (awake) {
                busy++;
                balance -= COST;
                boolean won = luck.unit() < 0.35 * (1 - quality);
                if (won) quality = Math.min(quality + GAIN * (0.5 + luck.unit()), 1);
                recent.add(won);
                if (recent.size() > 60) recent.remove();
            }
            if (policy.equals("metabolic") && awake) {
                best = Math.max(best, quality);
                long wins = recent.stream().filter(won -> won).count();
                if (recent.size() == 60                         // is it still paying?
                        && wins / 60.0 * GAIN * WORTH * 250 < COST) {
                    awake = false;
                    slept = 0;
                    best = quality;
                }
            } else if (policy.equals("metabolic")) {            // one bell stays awake
                slept++;
                if (quality < best - 0.05 || slept > 1500) {
                    awake = true;
                    recent.clear();
                }
            }
            balance += WORTH * quality;
            sum += quality;
        }
        print("%-10s awake %3s%%   mean quality %s   final balance %8s", policy,
                fixed(100.0 * busy / DAYS, 0), fixed(sum / DAYS, 2), fixed(balance, 0));
    }

    public static void main(String[] args) {
        for (String policy : new String[] {"never", "always", "metabolic"}) experiment(policy);
        Book.reason("6.5");
    }
}
