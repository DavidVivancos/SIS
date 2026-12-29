// Can a life continue in another language? Section 2.6.
//
//     build/hello_loop state 400
//
// The state is two plain files, `body` and `ledger`. Stop it, start it again,
// or let another language go on from there, and compare.
#include <exception>

#include "shared/letters.hpp"

int main(int argc, char** argv) try {
    std::string folder = argc > 1 ? argv[1] : "state";
    int cycles = argc > 2 ? std::atoi(argv[2]) : 400;
    auto [attempts, body] = letters::live(folder, cycles);
    std::printf("%zu attempts, %d misses: %s\n", attempts, letters::misses(body),
                body.c_str());
    sis::reason("2.6");
} catch (const std::exception& problem) {
    std::fprintf(stderr, "%s\n", problem.what());
    return 1;
}
