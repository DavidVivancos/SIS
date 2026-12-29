// How much progress does a judge see in nothing? Section 4.5.
//
// We ask it to compare a body with itself, a thousand times.
#include "shared/placebo.hpp"

// 1234567.8 is easier to read as 1,234,567.8
std::string commas(double x) {
    std::string out = sis::format("%.1f", x);
    for (int at = int(out.size()) - 5; at > 0; at -= 3) out.insert(std::size_t(at), ",");
    return out;
}

int main() {
    std::puts("trials  doubt  accepted of 1000  the ledger claims");
    for (auto [trials, doubt] : {std::pair(1, 0), {10, 0}, {10, 2}, {30, 3}}) {
        auto [accepted, claimed] = placebo::experiment(trials, doubt);
        std::printf("%6d  %5d  %16d  %s times faster\n", trials, doubt, accepted,
                    commas(claimed).c_str());
    }
    sis::reason("4.5");
}
