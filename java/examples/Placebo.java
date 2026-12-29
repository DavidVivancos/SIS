package examples;

import static sis.Text.fixed;
import static sis.Text.print;

import java.util.List;
import sis.*;

/**
 * How much progress does a judge see in nothing? Section 4.5.
 *
 * We ask it to compare a body with itself, a thousand times.
 */
public class Placebo {
    static final double TIME = 100, WOBBLE = 10;    // milliseconds: a 10% tremor in every run

    /** False accepts, and the speed that the ledger claims. */
    public record Result(int accepted, double claimed) {}

    public static Result experiment(int trials, double doubt) {
        var rng = new Rng(1);
        var clock = new Measure<String>("time", (body, round) -> TIME + WOBBLE * rng.normal());
        var judge = new Judge<>(new Intent<>("the same thing, faster", List.of(), List.of(clock)),
                trials, doubt, 0);
        int accepted = 0;
        double claimed = 1;
        for (int i = 0; i < 1000; i++) {
            var proof = judge.challenge("the same body", "the same body");
            if (!proof.accepted()) continue;
            accepted++;
            claimed *= 1 / (1 - proof.gain());
        }
        return new Result(accepted, claimed);
    }

    public static void main(String[] args) {
        print("trials  doubt  accepted of 1000  the ledger claims");
        for (int[] judge : new int[][] {{1, 0}, {10, 0}, {10, 2}, {30, 3}}) {
            var result = experiment(judge[0], judge[1]);
            // 1234567.8 is easier to read as 1,234,567.8
            String claim = fixed(result.claimed(), 1).replaceAll("(?<=\\d)(?=(\\d{3})+\\.)", ",");
            print("%6d  %5d  %16d  %s times faster", judge[0], judge[1], result.accepted(), claim);
        }
        Book.reason("4.5");
    }
}
