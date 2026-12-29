package examples;

import static sis.Text.print;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import sis.*;

/**
 * Can a life continue in another language? Section 2.6.
 *
 * <pre>java -cp build examples.HelloLoop state 400</pre>
 *
 * The state is two plain files, `body` and `ledger`. Stop it, start it again,
 * or let another language go on from there, and compare.
 */
public class HelloLoop {
    static final String WANT = "hello, world";
    static final String ABC = " ,abcdefghijklmnopqrstuvwxyz";
    public static final String SEED = "zqjx mwvkp f";

    static int misses(String text) {
        int count = 0;
        for (int i = 0; i < Math.min(text.length(), WANT.length()); i++)
            if (text.charAt(i) != WANT.charAt(i)) count++;
        return count;
    }

    public static final Intent<String> INTENT = new Intent<>("say hello",
            List.of(new Invariant<>("twelve letters", t -> t.length() == 12),
                    new Invariant<>("only the alphabet",
                            t -> t.chars().allMatch(c -> ABC.indexOf(c) >= 0))),
            List.of(new Measure<>("misses", (t, round) -> misses(t))));

    static String change(String body, int at, char letter) {
        return body.substring(0, at) + letter + body.substring(at + 1);
    }

    /** Blind: it knows the alphabet and nothing else. */
    static class OneLetter implements Maker<String> {
        private int at;
        private char letter;

        @Override
        public String suppose(String body, String aim, Rng rng) {
            at = rng.below(body.length());
            letter = ABC.charAt(rng.below(ABC.length()));
            return at + ":" + (letter == ' ' ? '_' : letter);
        }

        @Override
        public String build(String body, String idea) {
            return change(body, at, letter);
        }
    }

    public static Loop<String> run(Path folder, int cycles) throws IOException {
        Files.createDirectories(folder);
        Path place = folder.resolve("body");
        String body = Files.exists(place) ? Files.readString(place) : SEED;
        var loop = new Loop<>(new Judge<>(INTENT), new Budget(cycles * 4L),
                (old, now) -> now.length() <= 64, new OneLetter(), body,
                new Ledger(folder.resolve("ledger")));
        loop.run();
        Files.writeString(place, loop.body);
        return loop;
    }

    public static void main(String[] args) throws IOException {
        var folder = Path.of(args.length > 0 ? args[0] : "state");
        int cycles = args.length > 1 ? Integer.parseInt(args[1]) : 400;
        var loop = run(folder, cycles);
        print("%d attempts, %d misses: %s", loop.ledger.lines.size() - 1, misses(loop.body),
                loop.body);
        Book.reason("2.6");
    }
}
