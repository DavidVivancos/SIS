package sis;

/** What the judge says: '+' accept, '-' reject, '!' an invariant broke. */
public record Proof(char mark, double gain, long cost, String why) {
    public boolean accepted() {
        return mark == '+';
    }
}
