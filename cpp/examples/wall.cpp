// What if a never is false on the first day? Section 3.3.
//
// The game of game.cpp, with one more wish: that no player ever loses seven
// times in a row. First we write it as a never, then as something to improve.
#include "shared/game.hpp"

using game::Body, game::SEED;

// The longest run of defeats of any player in a few evenings.
int losing_streak(const Body& body, int round = 0) {
    int worst = 0;
    for (int i = 0; i < game::PLAYERS; i++)
        for (int evening = 0; evening < 6; evening++) {
            int run = 0;
            game::play(body, game::skill(i),
                       std::uint64_t(5000 + 100 * i + evening + 1000 * round),
                       [&](bool won) { worst = std::max(worst, run = won ? 0 : run + 1); });
        }
    return worst;
}

void run(const char* title, const sis::Intent<Body>& intent) {
    game::Turn maker;
    sis::Loop<Body> loop({intent, 5, 1.0}, {500 * 8}, sis::anywhere, maker, SEED);
    loop.run();
    int accepted = 0;
    for (const auto& e : loop.ledger.entries()) accepted += e.mark == '+';
    std::printf("%s: %2d accepted of %zu attempts, longest losing streak %d\n", title,
                accepted, loop.ledger.lines.size() - 1, losing_streak(loop.body));
}

int main() {
    std::printf("longest losing streak on the first day: %d\n", losing_streak(SEED));
    auto never = game::intent(), better = game::intent();
    never.invariants.push_back({"nobody loses seven times in a row",
                                [](const Body& b) { return losing_streak(b) < 7; }});
    better.measures.push_back({"losing streak", losing_streak, 0.5});
    run("as a never ", never);
    run("as a better", better);
    sis::reason("3.3");
}
