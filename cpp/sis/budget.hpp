// The budget: what the loop may spend. The unit is yours to choose: tokens,
// joules, seconds, coins, minutes of a person's attention.
#pragma once
#include <cstdint>
#include <limits>

namespace sis {

struct Budget {
    std::int64_t units;         // what is left
    std::int64_t reserve = 0;   // never spent: it pays for the way back
    std::int64_t per_cycle = std::numeric_limits<std::int64_t>::max();
    std::int64_t spent = 0;

    // No single idea may cost more than `per_cycle`.
    bool allows(std::int64_t cost = 1) const {
        return cost <= per_cycle && units - cost >= reserve;
    }

    void spend(std::int64_t cost) {
        units -= cost;
        spent += cost;
    }

    void earn(std::int64_t income) { units += income; }
};

}  // namespace sis
