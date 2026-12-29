// Checks a ledger written by anybody, in any language, and sums it up.
//
//     build/verify state/ledger
#include <algorithm>
#include <exception>

#include "sis/sis.hpp"

int main(int argc, char** argv) try {
    if (argc < 2) throw std::runtime_error("which ledger?");
    auto entries = sis::Ledger(argv[1]).entries();      // a broken chain stops here
    long long spent = 0;
    for (const auto& e : entries) spent += e.cost;
    std::printf("%zu entries, chain intact, %lld units spent\n", entries.size(), spent);
    for (char mark : {'+', '-', '!', '<', 'z', '='}) {
        auto count = std::count_if(entries.begin(), entries.end(),
                                   [&](const auto& e) { return e.mark == mark; });
        if (count) std::printf("   %c %3lld\n", mark, (long long)count);
    }
} catch (const std::exception& problem) {
    std::fprintf(stderr, "%s\n", problem.what());
    return 1;
}
