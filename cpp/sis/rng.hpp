// SplitMix64: the same numbers in every language, for ever.
#pragma once
#include <cstddef>
#include <cstdint>

namespace sis {

class Rng {
public:
    explicit Rng(std::uint64_t seed) : state(seed) {}

    std::uint64_t next() {
        state += 0x9E3779B97F4A7C15;
        std::uint64_t z = state;
        z = (z ^ (z >> 30)) * 0xBF58476D1CE4E5B9;
        z = (z ^ (z >> 27)) * 0x94D049BB133111EB;
        return z ^ (z >> 31);
    }

    // A whole number from 0 to n - 1.
    std::size_t below(std::size_t n) { return std::size_t(next() % n); }

    // A number in [0, 1).
    double unit() { return double(next() >> 11) / double(1ull << 53); }

    template <class Items> const auto& pick(const Items& items) {
        return items[below(items.size())];
    }

    // Sum of twelve uniforms: plain, portable, good enough.
    double normal() {
        double sum = 0;
        for (int i = 0; i < 12; i++) sum += unit();
        return sum - 6;
    }

private:
    std::uint64_t state;
};

}  // namespace sis
