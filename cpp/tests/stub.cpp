// The stub is so small that we do not test it: we try everything. We do not
// even have to run it, because the compiler can.
#include <cstdint>
#include <cstdio>

#include "sis/stub.hpp"

using sis::Stub;

// Where a device can be. Every state fits in one bit of a word of 64.
struct State {
    Stub stub;
    int sound;              // two bits: which slots hold a sound body
    int running;            // the slot now running

    constexpr std::uint64_t bit() const {
        return 1ull << (stub.good | stub.tries << 1 | sound << 3 | running << 5);
    }
};

// Follow every possible history of a device whose newcomers may be sound or
// broken, with the power failing at any moment, and check two promises.
// Returns the number of states, or 0 if a promise can be broken.
constexpr int histories() {
    std::uint64_t seen = 0, todo = State{{0, 0}, 1, 0}.bit();
    int count = 0;
    while (todo) {
        int n = 0;
        while (!(todo >> n & 1)) n++;
        State here = {{std::uint8_t(n & 1), std::uint8_t(n >> 1 & 3)}, n >> 3 & 3, n >> 5};
        seen |= here.bit();
        todo &= ~seen;
        count++;
        // promise 1: the slot marked good always holds a sound body
        if (!(here.sound >> here.stub.good & 1)) return 0;
        // promise 2: if nobody says that all is well, the fourth start at the
        // latest runs a sound body again
        State later = here;
        for (int i = 0; i < 4; i++) later.running = later.stub.start();
        if (!(here.sound >> later.running & 1)) return 0;

        // the power fails, or the device restarts
        State next = here;
        next.running = next.stub.start();
        todo |= next.bit() & ~seen;
        // a sound body that is running may say that all is well
        if (here.sound >> here.running & 1) {
            next = here;
            next.stub.keep(std::uint8_t(here.running));
            todo |= next.bit() & ~seen;
        }
        // somebody writes a newcomer, sound or broken, in the idle slot, but
        // only while the good body is the one that runs
        if (here.running == here.stub.good && here.stub.tries == 0) {
            next = here;
            next.stub.offer(3);
            int idle = 2 >> here.stub.good;
            next.sound = here.sound | idle;
            todo |= next.bit() & ~seen;
            next.sound = here.sound & ~idle;
            todo |= next.bit() & ~seen;
        }
    }
    return count;
}

static_assert(histories() > 0, "a history of the stub is not safe");

int main() { std::printf("%d states visited, all safe\n", histories()); }
