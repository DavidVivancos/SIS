package examples;

import static sis.Json.quote;
import static sis.Text.print;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import sis.*;

/**
 * How do I connect a maker of my own? Section 5.1.
 *
 * Any program that reads one JSON object and writes another can be a maker.
 * Replace the body of `propose` with a call to the best mind of your own time.
 * Nothing else has to change.
 *
 * <pre>
 * java -cp build examples.OutsideMaker demo
 * java -cp build examples.OutsideMaker demo python3 ../python/examples/outside_maker.py
 * </pre>
 */
public class OutsideMaker {
    /** Reads a body, an aim and a seed; writes a child, a reason and a price. */
    static String propose(String body, String aim, long seed) {
        var dice = new Rng(seed);
        int at = dice.below(body.length());
        char letter = HelloLoop.ABC.charAt(dice.below(HelloLoop.ABC.length()));
        return "{\"child\": " + quote(HelloLoop.change(body, at, letter))
                + ", \"why\": " + quote("put '" + letter + "' in place " + at) + ", \"cost\": 1}";
    }

    static void demo(List<String> command, int cycles) {
        var loop = new Loop<>(new Judge<>(HelloLoop.INTENT), new Budget(cycles * 4L),
                (old, now) -> now.length() <= 64, new CommandMaker(command, 20), HelloLoop.SEED,
                new Ledger());
        print("%s  ->  %s", HelloLoop.SEED, loop.run());
        print("%d answers from outside, last line of the ledger:", loop.ledger.lines.size() - 1);
        print("%s", loop.ledger.lines.get(loop.ledger.lines.size() - 1));
        Book.reason("5.1");
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 1) {
            demo(Arrays.asList(args).subList(1, args.length), 300);
        } else if (args.length == 1) {          // it hires itself, and it wakes up slowly
            demo(List.of(System.getProperty("java.home") + "/bin/java", "-cp",
                    System.getProperty("java.class.path"), OutsideMaker.class.getName()), 100);
        } else {
            var q = Json.object(new String(System.in.readAllBytes(), StandardCharsets.UTF_8));
            long seed = Long.parseUnsignedLong(q.get("seed"));
            print("%s", propose(q.get("body"), q.get("aim"), seed));
        }
    }
}
