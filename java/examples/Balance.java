package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import java.util.ArrayDeque;
import java.util.List;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import sis.*;

/**
 * What does the robot learn if its exam is perfect? Section 9.5.
 *
 * The body is two numbers: how strongly the ankles answer to the lean, and how
 * strongly to the speed of the fall. The same loop learns twice, in one perfect
 * world and in many imperfect ones. Then both meet robots they have never seen.
 */
public class Balance {
    static final double DT = 0.01, GRAVITY = 9.81, FALL = 3.0;
    static final int STEPS = 250;
    static final double[] SEED = {800, 150};        // what an engineer wrote by hand
    static final double[] SHAKE =
            LongStream.range(0, 997).mapToDouble(i -> new Rng(i).normal()).toArray();

    /** A robot and its world. The delay is in steps, the strength is of the ankles. */
    record Place(double mass, double height, int delay, double noise, double strength) {}

    static final Place DRAWING_BOARD = new Place(60, 0.90, 0, 0, 280);

    static double about(double value, double share, Rng rng) {
        return value * (1 + share * (2 * rng.unit() - 1));
    }

    /** The same robot after a year of real life, or its cousin. */
    static Place somewhere(Rng rng, double spread) {
        return new Place(about(60, 0.15 * spread, rng), about(0.90, 0.10 * spread, rng),
                1 + rng.below(8), 0.006 * rng.unit() * spread, about(280, 0.10 * spread, rng));
    }

    /** Seconds times radians away from upright; a fall costs a lot. */
    static double sway(double[] body, double push, Place place, int seed) {
        double stiff = body[0], damp = body[1], limit = place.strength();
        double lean = 0, speed = push, swayed = 0;
        var waiting = new ArrayDeque<Double>();
        for (int i = 0; i < place.delay(); i++) waiting.add(0.0);
        for (int k = 0; k < STEPS; k++) {
            double shake = place.noise() * SHAKE[(seed + 7 * k) % 997];
            double order = stiff * (lean + shake) + damp * (speed + 8 * shake);
            waiting.add(Math.min(Math.max(order, -limit), limit));
            speed += DT * (GRAVITY / place.height() * StrictMath.sin(lean)
                    - waiting.remove() / (place.mass() * place.height() * place.height()));
            lean += DT * speed;
            swayed += Math.abs(lean) * DT;
            if (Math.abs(lean) > 0.4) return FALL;                  // on the floor
        }
        return swayed;
    }

    static class Turn implements Maker<double[]> {
        private final double[] by = new double[2];

        @Override
        public String suppose(double[] body, String aim, Rng rng) {
            for (int i = 0; i < 2; i++)
                by[i] = rng.unit() < 0.7 ? StrictMath.exp(0.4 * rng.normal()) : 1;
            return "x" + fixed(by[0], 2) + " x" + fixed(by[1], 2);
        }

        @Override
        public double[] build(double[] body, String idea) {
            return new double[] {body[0] * by[0], body[1] * by[1]};
        }
    }

    static double[] learn(List<Place> places) {
        Measure.Of<double[]> exam = (body, round) -> {
            double sum = 0;
            for (int i = 0; round + 4 * i < places.size(); i++)
                for (double push : new double[] {0.15, 0.30, 0.45})
                    sum += sway(body, push, places.get(round + 4 * i), 31 * i);
            return sum;
        };
        var intent = new Intent<double[]>("stay on two feet and sway as little as possible",
                List.of(new Invariant<>("no wild orders",
                        b -> 0 < b[0] && b[0] < 5e4 && 0 < b[1] && b[1] < 2e4)),
                List.of(new Measure<>("sway", exam)));
        return new Loop<>(new Judge<>(intent, 4, 0, 0), new Budget(400 * 6), (old, now) -> true,
                new Turn(), SEED, new Ledger()).run();
    }

    static double averageSway(double[] body, List<Place> places) {
        double sum = 0;
        for (int i = 0; i < places.size(); i++) sum += sway(body, 0.3, places.get(i), 13 * i);
        return sum / places.size();
    }

    static String onTheFloor(double[] body, double push, List<Place> places) {
        double falls = 0;
        for (int i = 0; i < places.size(); i++)
            if (sway(body, push, places.get(i), 13 * i) == FALL) falls++;
        return fixed(100 * falls / places.size(), 0);
    }

    public static void main(String[] args) {
        var rng = new Rng(2);
        var perfect = List.of(DRAWING_BOARD, DRAWING_BOARD, DRAWING_BOARD, DRAWING_BOARD);
        var many = Stream.generate(() -> somewhere(rng, 1)).limit(16).toList();
        var unseen = Stream.generate(() -> somewhere(rng, 1.3)).limit(40).toList();

        print("                               sway          sway     falls after a push of");
        print("                               on paper    unseen     0.2   0.5   0.8");
        String[] titles = {"written by hand", "judged in one perfect world",
                "judged in many worlds"};
        double[][] bodies = {SEED, learn(perfect), learn(many)};
        for (int i = 0; i < 3; i++) {
            double[] body = bodies[i];
            print("%-28s   %s      %s    %3s%%  %3s%%  %3s%%   (%s, %s)", titles[i],
                    fixed(averageSway(body, perfect), 4), fixed(averageSway(body, unseen), 4),
                    onTheFloor(body, 0.2, unseen), onTheFloor(body, 0.5, unseen),
                    onTheFloor(body, 0.8, unseen), fixed(body[0], 0), fixed(body[1], 0));
        }
        Book.reason("9.5");
    }
}
