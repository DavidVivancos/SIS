// What a one-megabyte device keeps of the method: two slots and two bytes.
// No heap, no operating system, no dependencies. The loop itself lives elsewhere.
#pragma once
#include <cstdint>

namespace sis {

// The whole memory of the stub.
struct Stub {
    std::uint8_t good = 0;      // the slot that has proved itself: 0 or 1
    std::uint8_t tries = 0;     // chances that the newcomer in the other slot has left

    // A new body is in the idle slot, and its seal is correct.
    constexpr void offer(std::uint8_t chances) { tries = chances; }

    // Called at every start: which slot shall run? The chance is spent before
    // the newcomer runs, so a crash costs it one.
    constexpr std::uint8_t start() {
        if (tries == 0) return good;
        tries--;
        return std::uint8_t(1 - good);
    }

    // Called by a body that has done its work and is well.
    constexpr void keep(std::uint8_t running) {
        good = running & 1;
        tries = 0;
    }
};

static_assert(sizeof(Stub) == 2);

}  // namespace sis
