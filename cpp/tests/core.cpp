// Every promise of the method that a program can check.
#include <cstdio>
#include <filesystem>
#include <fstream>
#include <iterator>

#include "shared/letters.hpp"
#include "shared/placebo.hpp"
#if __has_include(<sys/wait.h>)
#include "sis/command.hpp"
#endif

using namespace sis;
namespace fs = std::filesystem;

#define CHECK(promise)                                                    \
    if (!(promise)) {                                                     \
        std::printf("line %d: this is not true: %s\n", __LINE__, #promise); \
        std::exit(1);                                                     \
    }

// Runs something that has to complain, and returns the complaint.
template <class Work> std::string complaint(Work work) {
    try {
        work();
    } catch (const std::exception& problem) {
        return problem.what();
    }
    return "";
}

std::string read(const fs::path& place) {
    std::ifstream file(place, std::ios::binary);
    return {std::istreambuf_iterator<char>(file), {}};
}

class OneLess : public Maker<long long> {
public:
    std::string suppose(const long long&, const std::string&, Rng&) override {
        return "one less";
    }
    long long build(const long long& body, const std::string&) override { return body - 1; }
};

const Intent<long long> SMALL = {
    "be small", {}, {{"size", [](const long long& b, int) { return double(b); }}}};

void known_numbers() {
    CHECK(Rng(0).next() == 0xE220A8397B1DCDAF);
    CHECK(digest("abc")
          == "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    CHECK(digest("")
          == "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
    CHECK(digest(std::string(1000, 'a'))
          == "41edece42d63e8d9bf515a9ba6932e1c20cbc9f5a5d134645adb5db1b9737ea3");
    CHECK(repr(0.1) == "0.1" && repr(3) == "3.0" && repr(-1.0 / 6) == "-0.16666666666666666");
    CHECK(repr(1e-7) == "1e-07" && repr(1234.5e20) == "1.2345e+23" && repr(0) == "0.0");
    CHECK(repr(123456789012345680) == "1.2345678901234568e+17" && repr(1e15) == "1000000000000000.0");
}

// The 800 attempts of the book, compared byte by byte with the ledger that the
// Python version wrote.
void the_golden_life_repeats_itself() {
    fs::path folder = fs::temp_directory_path() / "sis-golden-life-cpp";
    fs::remove_all(folder);
    letters::live(folder, 300);
    letters::live(folder, 500);                     // stopped and continued
    std::string golden = read("../golden/hello.ledger");
    CHECK(golden.size() == 52089);
    CHECK(read(folder / "ledger") == golden);
    std::ofstream(folder / "body", std::ios::binary) << "hello, wokld";
    CHECK(complaint([&] { letters::live(folder, 1); })
          == "this is not the body that the ledger knows");
    fs::remove_all(folder);
}

void one_altered_byte_breaks_the_chain() {
    Ledger ledger("../golden/hello.ledger");
    ledger.verify();
    CHECK(ledger.lines[99][3] == '-');
    ledger.lines[99][3] = '+';
    CHECK(complaint([&] { ledger.verify(); }) == "ledger broken at entry 99");
    ledger.lines = {"no tabs at all"};
    CHECK(complaint([&] { ledger.verify(); }) == "ledger broken at entry 0");
}

void reasons_cannot_break_the_format() {
    Ledger ledger;
    ledger.remember('-', "a", "b", 0, 1, "tab\there\nand  there ");
    CHECK(ledger.entry(0).why == "tab here and there");
}

void a_sound_judge_never_goes_down_whatever_the_maker() {
    Judge<double> judge = {{"be small", {}, {{"size", [](const double& b, int) { return b; }}}}};
    for (std::uint64_t seed = 0; seed < 20; seed++) {
        Rng rng(seed);
        double best = 100;
        for (int i = 0; i < 300; i++) {
            double child = best + 10 * rng.normal();
            bool accepted = judge.challenge(child, best).accepted();
            CHECK(accepted == (child < best));
            if (accepted) best = child;
        }
    }
}

void nothing_that_enters_is_beyond_recall() {
    OneLess maker;
    Loop<long long> loop({SMALL}, {7, 3}, anywhere, maker, 10);
    CHECK(loop.run() == 8);
    CHECK(loop.budget.units == 3);                  // the reserve is intact
    CHECK(loop.back("the world complained") && loop.body == 9);
    CHECK(loop.back("and complained again") && loop.body == 10);
    CHECK(!loop.back("born this way"));
    std::string marks;
    for (const auto& e : loop.ledger.entries()) marks += e.mark;
    CHECK(marks == "=++<<");
    CHECK(loop.ledger.tried(name(9LL), name(8LL)));
    loop.ledger.verify();
}

void a_keep_does_not_move_with_the_parents() {
    auto rule = keep<double>("size", [](const double& b) { return b; }, 100, 0.01);
    double size = 100;
    while (rule.holds(size + 1)) size++;
    CHECK(size == 101 && rule.name == "keep size");
}

void whatever_leaves_the_boundary_is_never_judged() {
    int asked = 0;
    Intent<long long> intent = {
        "x", {{"asked", [&](const long long&) { return ++asked > 0; }}}, {}};
    OneLess maker;
    Loop<long long> loop({intent}, {5}, [](auto&, auto&) { return false; }, maker, 10);
    loop.run();
    CHECK(asked == 0 && loop.body == 10 && loop.ledger.lines.size() == 6);
    CHECK(loop.ledger.entry(5).mark == '!');
}

void the_loop_can_look_before_it_proposes() {
    struct Told : OneLess {
        std::string suppose(const long long&, const std::string& aim, Rng&) override {
            return aim;
        }
    } maker;
    Loop<long long> loop({SMALL}, {2}, anywhere, maker, 10);
    loop.sense = [](const long long& body) { return "it weighs " + text(body); };
    loop.diagnose = [](const std::string& facts, const Ledger&, Rng&) {
        return facts + ", too much";
    };
    loop.run();
    CHECK(loop.ledger.entry(1).why == "it weighs 10, too much");
}

void the_placebo() {
    CHECK(placebo::experiment(1, 0).first == 481);
    CHECK(placebo::experiment(30, 3).first < 5);
}

void the_numbers_of_the_book() {
    using namespace theory;
    for (int level = 0; level < 6; level++) CHECK(depth(std::pow(64, level) * 4096) == level);
    CHECK(tests_needed(10, 10, 0.05, 0.2) == 13);
    CHECK(tests_needed(10, 1, 0.05, 0.2) == 1237);
    CHECK(tests_needed(10, 0.1, 0.05, 0.2) == 123652);
    CHECK(std::abs(failure_bound(1000) - 0.003) < 1e-5);
    CHECK(std::abs(best_step(0.05) - 19.5) < 0.05);
    double p = crossover(0.067, 0.309, 1, 1);
    CHECK(std::abs(p - 0.088) < 1e-3);
    CHECK(std::abs(viability(p, 0.067, 0.309, 1, 1) - 1) < 1e-12);
}

#if __has_include(<sys/wait.h>)
void a_maker_from_outside() {
    auto hire = [](const std::string& code) {
        CommandMaker maker({"/bin/sh", "-c", code}, 1);
        Loop<std::string> loop({letters::intent()}, {100}, anywhere, maker, letters::SEED);
        CHECK(loop.cycle());
        loop.ledger.verify();
        CHECK(loop.budget.spent > 0);
        return std::pair(loop.body, loop.budget.spent);
    };
    auto good = hire("cat > /dev/null; echo '{\"child\": \"hqjx m\\u0077vkp f\", \"why\": "
                     "\"an h\", \"cost\": 5}'");
    CHECK(good.first == "hqjx mwvkp f" && good.second == 8);
    for (const char* code : {"exit 1", "echo hello", "echo '[1, 2]'", "echo '{\"cost\": 1e999}'",
                             "sleep 9", "echo '{\"child\": \"zqjx mwvkp f\", \"cost\": -1000000}'",
                             "echo '{\"child\": \"too short\"}'", "echo '{\"child\": [1]}'",
                             "echo '{\"child'", "no-such-program"})
        CHECK(hire(code).first == letters::SEED);
}
#endif

int main() {
    known_numbers();
    the_golden_life_repeats_itself();
    one_altered_byte_breaks_the_chain();
    reasons_cannot_break_the_format();
    a_sound_judge_never_goes_down_whatever_the_maker();
    nothing_that_enters_is_beyond_recall();
    a_keep_does_not_move_with_the_parents();
    whatever_leaves_the_boundary_is_never_judged();
    the_loop_can_look_before_it_proposes();
    the_placebo();
    the_numbers_of_the_book();
#if __has_include(<sys/wait.h>)
    a_maker_from_outside();
#endif
    std::puts("all the promises are kept");
}
