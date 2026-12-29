package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import sis.Book;
import sis.Rng;
import sis.Theory;

/**
 * How large should a change be? Section 5.4.
 *
 * Every changed line has a chance `error` of being wrong, and one wrong line
 * sinks the whole change.
 */
public class Step {
    /** Lines that enter the body after one attempt. */
    static int attempt(int size, double error, Rng rng) {
        for (int line = 0; line < size; line++) if (rng.unit() < error) return 0;
        return size;
    }

    /** Nobody tells the loop its error rate. */
    static double selfTuning(double error) {
        final double target = 1 / Math.E;
        var rng = new Rng(3);
        double size = 1, sum = 0;
        for (int n = 0; n < 2000; n++) {
            boolean good = attempt((int) Math.max(1, Math.rint(size)), error, rng) > 0;
            size *= StrictMath.exp(good ? 0.06 * (1 - target) : -0.06 * target);
            size = Math.max(size, 1);
            if (n >= 1000) sum += size;
        }
        return sum / 1000;
    }

    public static void main(String[] args) {
        double[] errors = {0.02, 0.05, 0.10};
        for (double error : errors)
            print("error %s%%: best step %s lines", fixed(100 * error, 0),
                    fixed(Theory.bestStep(error), 1));
        print("%nlines  accepted  lines gained per attempt   (error 5%%)");
        for (int size : new int[] {1, 5, 10, 20, 40, 80}) {
            final int tries = 20000;
            var rng = new Rng(1 + size);
            int accepted = 0;
            for (int i = 0; i < tries; i++) if (attempt(size, 0.05, rng) > 0) accepted++;
            print("%5d   %5s%%   %s", size, fixed(100.0 * accepted / tries, 1),
                    fixed((double) accepted * size / tries, 2));
        }
        for (double error : errors)
            print("self-tuning at error %s%%: settles near %s lines", fixed(100 * error, 0),
                    fixed(selfTuning(error), 0));
        Book.reason("5.4");
    }
}
