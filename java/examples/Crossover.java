package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import sis.Book;
import sis.Rng;
import sis.Theory;

/**
 * When does a fixed judge stop being useful? Section 4.6.
 *
 * One judge stays for ever as it was on the first day. The other one grows.
 */
public class Crossover {
    static final double GAIN = 0.010, LOSS = 0.010;     // what changes do
    static final double NOISE = 0.020;                  // how badly we see

    /** How often a proposal is a real improvement, at this quality. */
    static double chance(double quality) {
        return 0.5 * (1 - quality);
    }

    static double falseAccepts(int trials) {
        return 1 - Theory.below((GAIN / 2 + LOSS) / (NOISE / Math.sqrt(trials)));
    }

    static double falseRejects(int trials) {
        return Theory.below((GAIN / 2 - GAIN) / (NOISE / Math.sqrt(trials)));
    }

    record Day(double quality, double claimed, int trials) {}

    static Day[] experiment(boolean rising) {
        var rng = new Rng(1);
        double quality = 0.10, claimed = 0.10;
        int trials = 4, accepted = 0;
        var trail = new Day[6001];
        for (int n = 1; n < trail.length; n++) {
            boolean good = rng.unit() < chance(quality);
            double effect = good ? GAIN : -LOSS;
            double seen = effect + NOISE / Math.sqrt(trials) * rng.normal();
            if (seen > GAIN / 2) {
                quality = Math.min(Math.max(quality + effect, 0), 1);
                claimed += seen;
                accepted++;
            }
            if (n % 200 == 0) {
                double a = falseAccepts(trials), b = falseRejects(trials);
                double p = (accepted / 200.0 - a) / ((1 - b) - a);      // read from the ledger
                p = Math.min(Math.max(p, 0.002), 0.98);
                while (rising && Theory.viability(p, falseAccepts(trials), falseRejects(trials),
                        GAIN, LOSS) < 4) trials++;
                accepted = 0;
            }
            trail[n] = new Day(quality, claimed, trials);
        }
        return trail;
    }

    public static void main(String[] args) {
        double a = falseAccepts(4), b = falseRejects(4), p = Theory.crossover(a, b, GAIN, LOSS);
        print("judge with 4 trials: false accepts %s%%, false rejects %s%%", fixed(100 * a, 1),
                fixed(100 * b, 1));
        print("crossover p* = %s, reached at quality %s%n", fixed(p, 3), fixed(1 - 2 * p, 2));
        Day[] fixed = experiment(false), rising = experiment(true);
        print("cycle    fixed judge            rising judge");
        print("         real  claimed          real  claimed  trials");
        for (int n : new int[] {1, 500, 1000, 2000, 4000, 6000}) {
            Day f = fixed[n], r = rising[n];
            print("%5d    %s  %s             %s  %s     %d", n, fixed(f.quality(), 2),
                    fixed(f.claimed(), 2), fixed(r.quality(), 2), fixed(r.claimed(), 2),
                    r.trials());
        }
        Book.reason("4.6");
    }
}
