package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import sis.Book;
import sis.Rng;

/**
 * What happens to a program that nobody touches? Section 1.3.
 *
 * A body is a point, and the world is a point that wanders. One copy is left
 * alone. The other one is given a blind loop.
 */
public class Drift {
    static final int SIZE = 12;             // how many things about the world matter
    static final int DAYS = 2000, TRIES = 6;
    static final double DRIFT = 0.03;

    static double fitness(double[] body, double[] world) {
        double apart = 0;
        for (int i = 0; i < SIZE; i++) apart += (body[i] - world[i]) * (body[i] - world[i]);
        return StrictMath.exp(-apart / SIZE);
    }

    public static void main(String[] args) {
        var rng = new Rng(11);
        var world = new double[SIZE];
        for (int i = 0; i < SIZE; i++) world[i] = rng.normal();
        double[] frozen = world.clone(), alive = world.clone();
        for (int day = 0; day < DAYS; day++) {
            for (int i = 0; i < SIZE; i++) world[i] += DRIFT * rng.normal();    // the world moves
            for (int i = 0; i < TRIES; i++) {                                   // the loop answers
                double[] child = alive.clone();
                child[rng.below(SIZE)] += 0.3 * rng.normal();
                if (fitness(child, world) > fitness(alive, world)) alive = child;
            }
            if (day % 250 == 0 || day == DAYS - 1)
                print("day %5d   frozen %s   alive %s", day, fixed(fitness(frozen, world), 2),
                        fixed(fitness(alive, world), 2));
        }
        Book.reason("1.3");
    }
}
