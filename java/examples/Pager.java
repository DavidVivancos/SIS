package examples;

import static sis.Text.fixed;
import static sis.Text.print;
import static sis.Text.signed;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.stream.LongStream;
import sis.*;

/**
 * Which page should leave the memory? Section 9.2.
 *
 * The body is three numbers that score every page. The judge replays recorded
 * traces. The rule of Belady, which knows the future, is there to compare.
 */
public class Pager {
    static final int FRAMES = 48, LENGTH = 5000;
    static final double[] FIFO = {1, 0, 0}, LRU = {0, 1, 0};    // age, idle time, use count

    /** A few hot pages, a long tail, and now and then somebody reads a file. */
    static int[] workload(long seed) {
        var rng = new Rng(seed);
        int[] hot = new int[36], trace = new int[LENGTH];
        for (int i = 0; i < hot.length; i++) hot[i] = rng.below(1000);
        for (int n = 0, scan = 0; n < LENGTH;) {
            if (scan > 0) trace[n++] = 5000 + scan--;
            else if (rng.unit() < 0.004) scan = 60 + rng.below(80);
            else if (rng.unit() < 0.85)
                trace[n++] = hot[(int) (hot.length * StrictMath.pow(rng.unit(), 1.6))];
            else trace[n++] = rng.below(1000);
            if (rng.unit() < 0.002) {                           // habits change
                int page = rng.below(1000);
                hot[rng.below(hot.length)] = page;
            }
        }
        return trace;
    }

    static class Page {
        int number, born, seen, uses;
    }

    /** Evict the page with the highest score. */
    static int misses(double[] body, int[] trace) {
        double age = body[0], idle = body[1], uses = body[2];
        var held = new ArrayList<Page>();
        int count = 0;
        for (int now = 0; now < trace.length; now++) {
            Page page = null;
            for (Page p : held) if (p.number == trace[now]) page = p;
            if (page == null) {
                count++;
                if (held.size() >= FRAMES) {
                    Page worst = null;
                    double highest = Double.NEGATIVE_INFINITY;
                    for (Page p : held) {
                        double score = age * (now - p.born) + idle * (now - p.seen) - uses * p.uses;
                        if (score > highest) {
                            highest = score;
                            worst = p;
                        }
                    }
                    held.remove(worst);
                }
                page = new Page();
                page.number = trace[now];
                page.born = now;
                held.add(page);
            }
            page.seen = now;
            page.uses++;
        }
        return count;
    }

    /** The page needed furthest in the future leaves. No real system can. */
    static int belady(int[] trace) {
        var nexts = new int[trace.length];
        var later = new HashMap<Integer, Integer>();
        for (int i = trace.length - 1; i >= 0; i--) {
            nexts[i] = later.getOrDefault(trace[i], Integer.MAX_VALUE);
            later.put(trace[i], i);
        }
        var held = new HashMap<Integer, Integer>();
        int count = 0;
        for (int i = 0; i < trace.length; i++) {
            if (!held.containsKey(trace[i])) {
                count++;
                if (held.size() >= FRAMES)
                    held.remove(held.entrySet().stream().max(Map.Entry.comparingByValue())
                            .orElseThrow().getKey());
            }
            held.put(trace[i], nexts[i]);
        }
        return count;
    }

    static String rate(ToIntFunction<int[]> rule, List<int[]> traces) {
        double count = traces.stream().mapToInt(rule).sum();
        return fixed(100 * count / (traces.size() * LENGTH), 1) + "%";
    }

    /** Turns one of three knobs, blindly. */
    static class Turn implements Maker<double[]> {
        private int at;
        private double by;

        @Override
        public String suppose(double[] body, String aim, Rng rng) {
            at = rng.below(3);
            by = StrictMath.pow(10, 3 * rng.unit() - 2) * rng.normal();
            return "knob " + at + " by " + signed(by, 3);
        }

        @Override
        public double[] build(double[] body, String idea) {
            double[] child = body.clone();
            child[at] += by;
            return child;
        }
    }

    static List<int[]> workloads(long from, long to) {
        return LongStream.range(from, to).mapToObj(Pager::workload).toList();
    }

    public static void main(String[] args) {
        var seen = workloads(1, 4);             // what the loop may study
        var hidden = workloads(100, 110);       // what it never sees
        var intent = new Intent<double[]>("keep the pages that will be needed",
                List.of(new Invariant<>("three numbers per page, no more", b -> b.length == 3)),
                List.of(new Measure<>("misses", (b, round) -> misses(b, seen.get(round)))));
        var loop = new Loop<>(new Judge<>(intent, 3, 0, 0.0005), new Budget(150 * 5),
                (old, now) -> true, new Turn(), FIFO, new Ledger());
        double[] rule = loop.run();
        print("miss rate on traces the loop never saw");
        print("  first in, first out   %s", rate(t -> misses(FIFO, t), hidden));
        print("  least recently used   %s", rate(t -> misses(LRU, t), hidden));
        print("  the loop's own rule   %s   (%s, %s, %s)", rate(t -> misses(rule, t), hidden),
                fixed(rule[0], 2), fixed(rule[1], 2), fixed(rule[2], 2));
        print("  knowing the future    %s", rate(Pager::belady, hidden));
        Book.reason("9.2");
    }
}
