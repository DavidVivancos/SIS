// Whom should we hire, if we do not know? Section 5.5.
//
// Four blind makers work alone on the same problem. Then all of them share
// one budget.
#include <functional>
#include <memory>

#include "shared/sine.hpp"

using sine::Body, sine::Nudge;
using Hired = std::shared_ptr<sis::Maker<Body>>;

// The worst error after every attempt.
std::vector<double> race(Hired maker, const std::string& purpose, int attempts = 6000) {
    sis::Loop<Body> loop({sine::intent()}, {1'000'000'000}, sis::anywhere, *maker,
                         sine::TAYLOR);
    loop.ledger.remember('z', "-", "-", 0, 0, purpose);         // a different future
    auto team = std::dynamic_pointer_cast<sis::Portfolio<Body>>(maker);
    std::vector<double> errors;
    double now = sine::worst_error(loop.body);
    for (int n = 0; n < attempts; n++) {
        loop.cycle();
        double after = sine::worst_error(loop.body);
        if (team) team->reward(std::log(now / after), 1);
        errors.push_back(now = after);
    }
    return errors;
}

int main() {
    using Hire = std::function<Hired()>;
    Hire bold = [] { return std::make_shared<Nudge>(-3, -1, 0); };      // big single moves
    Hire careful = [] { return std::make_shared<Nudge>(-5, -3, 0); };   // small ones
    Hire bold_team = [] { return std::make_shared<Nudge>(-3, -1, 1); }; // everything at once
    Hire careful_team = [] { return std::make_shared<Nudge>(-5, -3, 1); };
    Hire all = [&] {
        return std::make_shared<sis::Portfolio<Body>>(
            std::vector{bold(), careful(), bold_team(), careful_team()});
    };

    const int runs = 12;
    std::printf("worst error after      200      1000      6000 attempts "
                "(typical of %d runs)\n", runs);
    for (const auto& [title, hire] :
         {std::pair("bold", bold), {"careful", careful}, {"bold team", bold_team},
          {"careful team", careful_team}, {"the portfolio", all}}) {
        std::array<double, 3> sum{};
        for (int r = 0; r < runs; r++) {
            auto errors = race(hire(), "race " + std::to_string(r));
            for (std::size_t i = 0; i < 3; i++)
                sum[i] += std::log(errors[std::array{199, 999, 5999}[i]]);
        }
        std::printf("%-15s  %.6f  %.6f  %.6f\n", title, std::exp(sum[0] / runs),
                    std::exp(sum[1] / runs), std::exp(sum[2] / runs));
    }
    sis::reason("5.5");
}
