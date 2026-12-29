// How large should a change be? Section 5.4.
//
// Every changed line has a chance `error` of being wrong, and one wrong line
// sinks the whole change.
#include <algorithm>
#include <cmath>

#include "sis/sis.hpp"

// Lines that enter the body after one attempt.
int attempt(int size, double error, sis::Rng& rng) {
    for (int line = 0; line < size; line++)
        if (rng.unit() < error) return 0;
    return size;
}

// Nobody tells the loop its error rate.
double self_tuning(double error, int cycles = 2000) {
    const double target = 1 / std::exp(1.0);
    sis::Rng rng(3);
    double size = 1, sum = 0;
    for (int n = 0; n < cycles; n++) {
        bool good = attempt(std::max(1, int(std::nearbyint(size))), error, rng);
        size *= std::exp(good ? 0.06 * (1 - target) : -0.06 * target);
        size = std::max(size, 1.0);
        if (n >= cycles - 1000) sum += size;
    }
    return sum / 1000;
}

int main() {
    for (double error : {0.02, 0.05, 0.10})
        std::printf("error %.0f%%: best step %.1f lines\n", 100 * error,
                    sis::theory::best_step(error));
    std::puts("\nlines  accepted  lines gained per attempt   (error 5%)");
    for (int size : {1, 5, 10, 20, 40, 80}) {
        const int tries = 20000;
        sis::Rng rng(std::uint64_t(1 + size));
        int accepted = 0;
        for (int i = 0; i < tries; i++) accepted += attempt(size, 0.05, rng) > 0;
        std::printf("%5d   %5.1f%%   %.2f\n", size, 100.0 * accepted / tries,
                    double(accepted) * size / tries);
    }
    for (double error : {0.02, 0.05, 0.10})
        std::printf("self-tuning at error %.0f%%: settles near %.0f lines\n",
                    100 * error, self_tuning(error));
    sis::reason("5.4");
}
