package examples;

import static sis.Text.print;

import java.nio.file.Path;
import sis.Ledger;

/**
 * Checks a ledger written by anybody, in any language, and sums it up.
 *
 * <pre>java -cp build examples.Verify state/ledger</pre>
 */
public class Verify {
    public static void main(String[] args) {
        if (args.length == 0) throw new IllegalArgumentException("which ledger?");
        var entries = new Ledger(Path.of(args[0])).entries();       // a broken chain stops here
        print("%d entries, chain intact, %d units spent", entries.size(),
                entries.stream().mapToLong(Ledger.Entry::cost).sum());
        for (char mark : "+-!<z=".toCharArray()) {
            long count = entries.stream().filter(e -> e.mark() == mark).count();
            if (count > 0) print("   %c %3d", mark, count);
        }
    }
}
