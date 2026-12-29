// How much is a failure worth? Section 7.3.
//
// The first program of the book, with and without a memory.
#include <set>

#include "shared/letters.hpp"

using namespace letters;

// Tries until the program says hello.
int attempts(bool remember, std::uint64_t seed, int limit = 20000) {
    sis::Rng rng(seed);
    std::string body = SEED;
    std::set<std::pair<std::size_t, char>> refused;
    int tries = 0;
    while (misses(body) && tries < limit) {
        std::size_t at = rng.below(body.size());
        char letter = rng.pick(ABC);
        if (remember && (refused.count({at, letter}) || body[at] == letter))
            continue;                       // already paid for: costs nothing
        refused.insert({at, letter});
        std::string child = body;
        child[at] = letter;
        if (misses(child) < misses(body)) body = child;
        tries++;
    }
    return tries;
}

double average(bool remember, int runs = 400) {
    double sum = 0;
    for (int seed = 0; seed < runs; seed++) sum += attempts(remember, std::uint64_t(seed));
    return sum / runs;
}

int main() {
    double without = average(false), with = average(true);
    std::printf("without memory: %.0f attempts on average\n", without);
    std::printf("with memory:    %.0f attempts on average\n", with);
    std::printf("the ledger is worth a factor of %.1f\n", without / with);
    sis::reason("7.3");
}
