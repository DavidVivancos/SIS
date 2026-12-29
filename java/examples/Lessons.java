package examples;

import static sis.Text.print;

import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import sis.Book;
import sis.Ledger;

/**
 * What do twenty thousand lines have to say? Section 7.5.
 *
 * The ledger of Sine.java, read by the size of each jump.
 */
public class Lessons {
    /** Attempts and successes for every size of jump. */
    static TreeMap<Integer, int[]> lessons(List<Ledger.Entry> entries, int since) {
        var table = new TreeMap<Integer, int[]>(Comparator.reverseOrder());
        for (var e : entries) {
            if (e.mark() == '=' || e.n() <= since) continue;
            double jump = 0;
            for (String word : e.why().substring("nudge ".length()).split(" "))
                jump = Math.max(jump, Math.abs(Double.parseDouble(word)));
            int size = (int) Math.floor(StrictMath.log10(jump));
            int[] row = table.computeIfAbsent(size, new_ -> new int[2]);
            row[0]++;
            if (e.mark() == '+') row[1]++;
        }
        return table;
    }

    public static void main(String[] args) {
        var entries = Sine.run(20000).ledger.entries();
        var later = lessons(entries, 2000);
        print("size of the jump      all 20,000 attempts    after attempt 2,000");
        lessons(entries, 0).forEach((size, all) -> {
            int[] late = later.getOrDefault(size, new int[2]);
            print("about 1e%+03d          %4d of %5d           %4d of %5d", size, all[1], all[0],
                    late[1], late[0]);
        });
        Book.reason("7.5");
    }
}
