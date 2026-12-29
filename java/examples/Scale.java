package examples;

import static sis.Ledger.digest;
import static sis.Text.fixed;
import static sis.Text.print;

import java.util.ArrayList;
import java.util.List;
import sis.Book;
import sis.Theory;

/**
 * What does a change cost in a very large body? Section 8.3.
 *
 * A body of many cells, sixty-four to a parent. We change one cell and count
 * how many judgements are needed, in two ways.
 */
public class Scale {
    static final int BRANCH = 64, CELL = 4096;

    /** Level 0 holds the cells; every level above holds the contracts. */
    static class Tree {
        final List<String[]> levels = new ArrayList<>();
        int judged = 0;

        Tree(int cells) {
            var level = new String[cells];
            for (int i = 0; i < cells; i++) level[i] = digest("cell " + i);
            levels.add(level);
            while (level.length > 1) {
                level = new String[(level.length + BRANCH - 1) / BRANCH];
                levels.add(level);
                for (int i = 0; i < level.length; i++) level[i] = judge(levels.size() - 1, i);
            }
        }

        String judge(int level, int at) {
            judged++;                           // one contract checked
            String[] below = levels.get(level - 1);
            var parts = new StringBuilder();
            for (int i = at * BRANCH; i < Math.min((at + 1) * BRANCH, below.length); i++)
                parts.append(below[i]);
            return digest(parts.toString());
        }

        /** The careless way: something changed, so check it all. */
        int judgeEverything() {
            judged = levels.get(0).length;
            for (int up = 1; up < levels.size(); up++)
                for (int i = 0; i < levels.get(up).length; i++) judge(up, i);
            return judged;
        }

        /** The careful way: only the path from the cell to the root. */
        int change(int cell, String content) {
            judged = 1;
            levels.get(0)[cell] = digest(content);
            for (int up = 1; up < levels.size(); up++) {
                cell /= BRANCH;
                levels.get(up)[cell] = judge(up, cell);
            }
            return judged;
        }
    }

    static String words(double size) {
        String[] units = {"bytes", "KB", "MB", "GB", "TB"};
        int unit = 0;
        for (; size >= 1024 && unit < 4; size /= 1024) unit++;
        return fixed(size, 0) + " " + units[unit];
    }

    public static void main(String[] args) {
        print("body      cells   levels   all    path   time all   time path");
        for (int cells : new int[] {1, 64, 4096, 262144}) {
            var tree = new Tree(cells);
            long t0 = System.nanoTime();
            int everything = tree.judgeEverything();
            long t1 = System.nanoTime();
            int path = tree.change(cells / 2, "new content");
            long t2 = System.nanoTime();
            double size = (double) cells * CELL;
            print("%-8s %7d   %d   %7d   %3d   %7s ms  %6s ms", words(size), cells,
                    Theory.depth(size), everything, path, fixed((t1 - t0) / 1e6, 2),
                    fixed((t2 - t1) / 1e6, 3));
        }
        for (double size : new double[] {StrictMath.pow(2, 36), StrictMath.pow(2, 42)})
            print("%-8s %,12d cells, %d levels, path of %d judgements", words(size),
                    (long) (size / CELL), Theory.depth(size), Theory.depth(size) + 1);
        Book.reason("8.3");
    }
}
