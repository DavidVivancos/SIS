// Can it find an answer that nobody has given it? Section 2.7.
//
// A sine for a machine that has none: three coefficients, four multiplications.
#include "shared/sine.hpp"

using sine::TAYLOR, sine::worst_error;

int main() {
    int improvements;
    auto loop = sine::run(improvements);
    for (const auto& [title, c] : {std::pair("textbook", TAYLOR), {"the loop", loop.body}})
        std::printf("%s   %.6f   (%.7f, %.7f, %.7f)\n", title, worst_error(c),
                    c[0], c[1], c[2]);
    std::printf("%d improvements in %zu attempts, %.0f times better\n", improvements,
                loop.ledger.lines.size() - 1,
                worst_error(TAYLOR) / worst_error(loop.body));
    sis::reason("2.7");
}
