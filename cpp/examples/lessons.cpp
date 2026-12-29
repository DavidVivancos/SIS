// What do twenty thousand lines have to say? Section 7.5.
//
// The ledger of sine.cpp, read by the size of each jump.
#include <functional>
#include <map>

#include "shared/sine.hpp"

struct Count { int tried = 0, won = 0; };
using Table = std::map<int, Count, std::greater<int>>;

// Attempts and successes for every size of jump.
Table lessons(const std::vector<sis::Entry>& entries, int since = 0) {
    Table table;
    for (const auto& e : entries) {
        if (e.mark == '=' || e.n <= since) continue;
        double jump = 0;
        for (const auto& word : sis::words(e.why))
            jump = std::max(jump, std::abs(std::strtod(word.c_str(), nullptr)));
        Count& row = table[int(std::floor(std::log10(jump)))];
        row.tried++;
        row.won += e.mark == '+';
    }
    return table;
}

int main() {
    int improvements;
    auto entries = sine::run(improvements).ledger.entries();
    auto first = lessons(entries), later = lessons(entries, 2000);
    std::puts("size of the jump      all 20,000 attempts    after attempt 2,000");
    for (const auto& [size, all] : first)
        std::printf("about 1e%+03d          %4d of %5d           %4d of %5d\n", size,
                    all.won, all.tried, later[size].won, later[size].tried);
    sis::reason("7.5");
}
