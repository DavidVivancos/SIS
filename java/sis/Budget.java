package sis;

/**
 * The budget: what the loop may spend. The unit is yours to choose: tokens,
 * joules, seconds, coins, minutes of a person's attention.
 */
public final class Budget {
    public long units;                              // what is left
    public final long reserve;                      // never spent: it pays for the way back
    public final long perCycle;                     // no single idea may cost more
    public long spent = 0;

    public Budget(long units) {
        this(units, 0, Long.MAX_VALUE);
    }

    public Budget(long units, long reserve, long perCycle) {
        this.units = units;
        this.reserve = reserve;
        this.perCycle = perCycle;
    }

    public boolean allows(long cost) {
        return cost <= perCycle && units - cost >= reserve;
    }

    public void spend(long cost) {
        units -= cost;
        spent += cost;
    }

    public void earn(long income) {
        units += income;
    }
}
