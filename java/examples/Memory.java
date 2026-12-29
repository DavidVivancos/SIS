package examples;

import static examples.HelloLoop.ABC;
import static examples.HelloLoop.SEED;
import static examples.HelloLoop.change;
import static examples.HelloLoop.misses;
import static sis.Text.fixed;
import static sis.Text.print;

import java.util.HashSet;
import sis.Book;
import sis.Rng;

/**
 * How much is a failure worth? Section 7.3.
 *
 * The first program of the book, with and without a memory.
 */
public class Memory {
    /** Tries until the program says hello. */
    static int attempts(boolean remember, long seed) {
        var rng = new Rng(seed);
        String body = SEED;
        var refused = new HashSet<String>();
        int tries = 0;
        while (misses(body) > 0 && tries < 20000) {
            int at = rng.below(body.length());
            char letter = ABC.charAt(rng.below(ABC.length()));
            if (remember && (refused.contains(at + ":" + letter) || body.charAt(at) == letter))
                continue;                       // already paid for: costs nothing
            refused.add(at + ":" + letter);
            String child = change(body, at, letter);
            if (misses(child) < misses(body)) body = child;
            tries++;
        }
        return tries;
    }

    static double average(boolean remember) {
        double sum = 0;
        for (int seed = 0; seed < 400; seed++) sum += attempts(remember, seed);
        return sum / 400;
    }

    public static void main(String[] args) {
        double without = average(false), with = average(true);
        print("without memory: %s attempts on average", fixed(without, 0));
        print("with memory:    %s attempts on average", fixed(with, 0));
        print("the ledger is worth a factor of %s", fixed(without / with, 1));
        Book.reason("7.3");
    }
}
