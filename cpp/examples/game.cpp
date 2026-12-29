// How difficult should the next round be? Section 9.4.
//
// The body is a rule with three numbers: where the difficulty starts, how much
// it rises after a win and how much it falls after a defeat. The intent: every
// player, clumsy or brilliant, should win about six times in ten.
#include "shared/game.hpp"

int main() {
    game::Turn maker;
    sis::Loop<game::Body> loop({game::intent(), 5, 1.0}, {250 * 8}, sis::anywhere, maker,
                               game::SEED);
    loop.run();
    std::printf("skill of the player     ");
    for (int i = 0; i < game::PLAYERS; i++)
        std::printf("%s%.1f", i ? "  " : "", game::skill(i));
    for (const auto& [title, body] : {std::pair("one difficulty for all", game::SEED),
                                      {"the loop's rule       ", loop.body}}) {
        std::printf("\n%s", title);
        for (double w : game::table(body, 40, 531441)) std::printf("  %2.0f%%", 100 * w);
    }
    auto [start, up, down] = loop.body;
    std::printf("\nstart %.2f, up %.3f after a win, down %.3f after a defeat: ratio %.2f\n",
                start, up, down, down / up);
    sis::reason("9.4");
}
