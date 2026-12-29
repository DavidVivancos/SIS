package sis;

/**
 * Anything that proposes. The loop never needs to trust it.
 * Two movements of the loop live here: suppose and build.
 */
public interface Maker<B> {
    String suppose(B body, String aim, Rng rng);

    B build(B body, String idea);

    /** What the last idea has cost. */
    default long cost() {
        return 1;
    }
}
