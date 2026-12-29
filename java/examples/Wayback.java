package examples;

import static examples.Crossover.GAIN;
import static examples.Crossover.LOSS;
import static examples.Crossover.NOISE;
import static examples.Crossover.chance;
import static sis.Text.fixed;
import static sis.Text.print;

import sis.Book;
import sis.Rng;

/**
 * What does it change to be able to return? Section 7.4.
 *
 * The world of Crossover.java again, with its modest judge of four trials. In
 * one run whatever was accepted stays for ever. In the other, it can be undone.
 */
public class Wayback {
    static void experiment(boolean wayBack) {
        final int trials = 4, uses = 25;
        var rng = new Rng(1);
        double quality = 0.10;
        int accepted = 0, harmful = 0, undone = 0, regretted = 0;
        for (int n = 0; n < 6000; n++) {
            boolean good = rng.unit() < chance(quality);
            double effect = good ? GAIN : -LOSS;
            double seen = effect + NOISE / Math.sqrt(trials) * rng.normal();
            if (seen <= GAIN / 2) continue;
            accepted++;                                         // the judge accepts
            if (!good) harmful++;
            double before = quality;
            quality = Math.min(quality + effect, 1);
            double felt = effect + NOISE / Math.sqrt(uses) * rng.normal();
            if (wayBack && felt < 0) {                          // the world objects
                undone++;
                if (good) regretted++;
                quality = before;
            }
        }
        print("%s quality %s, %d accepted, %d harmful, %d undone, %d regretted",
                wayBack ? "with the way back:   " : "without the way back:", fixed(quality, 2),
                accepted, harmful, undone, regretted);
    }

    public static void main(String[] args) {
        experiment(false);
        experiment(true);
        Book.reason("7.4");
    }
}
