package sis;

/**
 * What a very small device keeps of the method: two slots and two bytes.
 * The loop itself lives elsewhere.
 */
public final class Stub {
    public byte good = 0;       // the slot that has proved itself: 0 or 1
    public byte tries = 0;      // chances that the newcomer in the other slot has left

    /** A new body is in the idle slot, and its seal is correct. */
    public void offer(int chances) {
        tries = (byte) chances;
    }

    /**
     * Called at every start: which slot shall run? The chance is spent before
     * the newcomer runs, so a crash costs it one.
     */
    public int start() {
        if (tries == 0) return good;
        tries--;
        return 1 - good;
    }

    /** Called by a body that has done its work and is well. */
    public void keep(int running) {
        good = (byte) (running & 1);
        tries = 0;
    }
}
