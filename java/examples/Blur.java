package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sis.*;

/**
 * How many multiplications does a blur need? Section 9.3.
 *
 * The body is a recipe of passes over the image. The judge never looks at a
 * picture: it calculates how far any pixel of any image could move.
 */
public class Blur {
    /**
     * One pass: "both", "across" or "down". The weights are nine lines of nine
     * for "both", and one line for the others.
     */
    record Pass(String name, double[][] weights) {
        boolean both() {
            return name.equals("both");
        }

        double[] line() {
            return weights[0];
        }

        @Override
        public String toString() {
            String all = Arrays.stream(weights).map(Text::tuple).collect(Collectors.joining(", "));
            return "('" + name + "', " + (both() ? "(" + all + ")" : all) + ")";
        }
    }

    record Recipe(List<Pass> passes) {
        @Override
        public String toString() {
            return passes.stream().map(Pass::toString).collect(
                    Collectors.joining(", ", "(", passes.size() == 1 ? ",)" : ")"));
        }
    }

    static double total(double[] line) {
        double sum = 0;
        for (double v : line) sum += v;
        return sum;
    }

    static double[] scaled(double[] line) {
        double whole = total(line);
        return Arrays.stream(line).map(v -> v / whole).toArray();
    }

    static double[] bell(int radius, double width) {
        var line = new double[2 * radius + 1];
        for (int i = -radius; i <= radius; i++)
            line[i + radius] = StrictMath.exp(-(i * i) / (2 * width * width));
        return scaled(line);
    }

    static final int SIZE = 9;
    static final double[][] KERNEL = new double[SIZE][SIZE];    // nine by nine, by the book
    static final Recipe SEED = new Recipe(List.of(new Pass("both", KERNEL)));

    static {
        double[] row = bell(4, 1.4);
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++) KERNEL[y][x] = row[x] * row[y];
    }

    /** Apply one pass of the recipe to a grid. */
    static double[][] spread(double[][] grid, Pass pass) {
        double[][] rows = pass.weights();
        if (pass.name().equals("down"))
            rows = Arrays.stream(pass.line()).mapToObj(w -> new double[] {w})
                    .toArray(double[][]::new);
        var out = new double[grid.length + rows.length - 1][grid[0].length + rows[0].length - 1];
        for (int y = 0; y < grid.length; y++)
            for (int x = 0; x < grid[0].length; x++)
                for (int j = 0; j < rows.length; j++)
                    for (int i = 0; i < rows[0].length; i++)
                        out[y + j][x + i] += grid[y][x] * rows[j][i];
        return out;
    }

    static double at(double[][] grid, int y, int x) {
        return 0 <= y && y < grid.length && 0 <= x && x < grid[0].length ? grid[y][x] : 0;
    }

    /** Levels of 255 by which any pixel of any image could differ. */
    static double worstChange(Recipe body) {
        double[][] grid = {{1.0}};                              // a single white dot
        for (Pass pass : body.passes()) grid = spread(grid, pass);
        int h = grid.length, w = grid[0].length, top = (h - SIZE) >> 1, left = (w - SIZE) >> 1;
        double moved = 0;
        for (int y = Math.min(0, top); y < Math.max(h, top + SIZE); y++)
            for (int x = Math.min(0, left); x < Math.max(w, left + SIZE); x++)
                moved += Math.abs(at(grid, y, x) - at(KERNEL, y - top, x - left));
        return 255 * moved;
    }

    /** Per pixel of the image. */
    static int multiplications(Recipe body) {
        return body.passes().stream().mapToInt(p -> p.weights().length * p.line().length).sum();
    }

    /** Knows five things one can do to a recipe, not which of them is wise. */
    static class Cook implements Maker<Recipe> {
        private Rng rng;
        private String what;
        private int at;

        @Override
        public String suppose(Recipe body, String aim, Rng rng) {
            this.rng = rng;
            what = rng.pick(List.of("split", "trim", "nudge", "drop", "merge"));
            at = rng.below(body.passes().size());
            return what + " pass " + (at + 1);
        }

        @Override
        public Recipe build(Recipe parent, String idea) {
            var body = new ArrayList<>(parent.passes());
            Pass pass = body.get(at);
            double[] line = pass.line().clone();
            if (what.equals("split") && pass.both()) {
                double[] across = new double[line.length], down = new double[line.length];
                for (int y = 0; y < down.length; y++) {
                    down[y] = total(pass.weights()[y]);
                    for (int x = 0; x < across.length; x++) across[x] += pass.weights()[y][x];
                }
                body.set(at, new Pass("across", new double[][] {across}));
                body.add(at + 1, new Pass("down", new double[][] {down}));
            } else if (what.equals("trim") && !pass.both() && line.length > 2) {
                double[] inner = Arrays.copyOfRange(line, 1, line.length - 1);
                body.set(at, new Pass(pass.name(), new double[][] {scaled(inner)}));
            } else if (what.equals("nudge") && !pass.both()) {
                int i = rng.below(line.length);
                line[i] += 0.003 * rng.normal();
                line[line.length - 1 - i] = line[i];
                body.set(at, new Pass(pass.name(), new double[][] {scaled(line)}));
            } else if (what.equals("drop") && body.size() > 1) {
                body.remove(at);
            } else if (what.equals("merge") && body.size() > 1) {
                int before = Math.floorMod(at - 1, body.size());
                body.set(at, body.set(before, pass));
            }
            return new Recipe(body);
        }
    }

    /** `allowed`: how many levels of 255 a pixel may change, at the very most. */
    static Recipe run(double allowed) {
        String limit = allowed < 1 ? "" + allowed : fixed(allowed, 0);
        var intent = new Intent<Recipe>("the same blur, cheaper",
                List.of(new Invariant<>("something is left", b -> !b.passes().isEmpty()),
                        new Invariant<>("no pixel moves by more than " + limit,
                                b -> worstChange(b) <= allowed)),
                List.of(new Measure<>("multiplications", (b, round) -> multiplications(b)),
                        new Measure<>("worst change", (b, round) -> 1 + worstChange(b), 0.01)));
        return new Loop<>(new Judge<>(intent), new Budget(1500 * 5), (old, now) -> true,
                new Cook(), SEED, new Ledger()).run();
    }

    public static void main(String[] args) {
        print("by the book: %d multiplications per pixel", multiplications(SEED));
        print("allowed change   multiplications   proven worst change   passes");
        for (double allowed : new double[] {0.5, 1, 2, 4, 8, 16, 32}) {
            Recipe body = run(allowed);
            print("%9s        %6d   %15s            %d", fixed(allowed, 1), multiplications(body),
                    fixed(worstChange(body), 2), body.passes().size());
        }
        Book.reason("9.3");
    }
}
