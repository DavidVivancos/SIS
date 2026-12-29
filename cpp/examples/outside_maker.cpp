// How do I connect a maker of my own? Section 5.1.
//
// Any program that reads one JSON object and writes another can be a maker.
// Replace the body of `propose` with a call to the best mind of your own time.
// Nothing else has to change.
//
//     build/outside_maker demo
//     build/outside_maker demo python3 ../python/examples/outside_maker.py
#include <iostream>
#include <iterator>

#include "shared/letters.hpp"
#include "sis/command.hpp"

using sis::json::quote;

// Reads a body, an aim and a seed; writes a child, a reason and a price.
std::string propose(const std::string& body, const std::string& /* aim */,
                    std::uint64_t seed) {
    sis::Rng dice(seed);
    std::size_t at = dice.below(body.size());
    char letter = dice.pick(letters::ABC);
    std::string child = body;
    child[at] = letter;
    return "{\"child\": " + quote(child) + ", \"why\": "
         + quote(sis::format("put '%c' in place %zu", letter, at)) + ", \"cost\": 1}";
}

void demo(const std::vector<std::string>& command, int cycles = 300) {
    sis::CommandMaker maker(command, 20);
    sis::Loop<std::string> loop(
        {letters::intent()}, {cycles * 4},
        [](const auto&, const auto& now) { return now.size() <= 64; }, maker, letters::SEED);
    loop.run();
    std::printf("%s  ->  %s\n", letters::SEED.c_str(), loop.body.c_str());
    std::printf("%d answers from outside, last line of the ledger:\n%s\n", cycles,
                loop.ledger.lines.back().c_str());
    sis::reason("5.1");
}

int main(int argc, char** argv) {
    if (argc > 1 && std::string(argv[1]) == "demo") {
        std::vector<std::string> command(argv + 2, argv + argc);
        if (command.empty()) command = {argv[0]};       // it hires itself
        demo(command);
    } else {
        std::string question((std::istreambuf_iterator<char>(std::cin)), {});
        auto q = sis::json::Reader(question).object();
        std::cout << propose(q["body"], q["aim"], std::stoull(q["seed"])) << "\n";
    }
}
