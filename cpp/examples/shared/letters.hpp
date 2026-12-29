// The first program of the book, as a loop: its intent and its blind maker.
#pragma once
#include <filesystem>
#include <fstream>
#include <iterator>
#include <string>

#include "sis/sis.hpp"

namespace letters {

const std::string WANT = "hello, world";
const std::string ABC = " ,abcdefghijklmnopqrstuvwxyz";
const std::string SEED = "zqjx mwvkp f";

inline int misses(const std::string& text) {
    int count = 0;
    for (std::size_t i = 0; i < text.size() && i < WANT.size(); i++)
        count += text[i] != WANT[i];
    return count;
}

inline sis::Intent<std::string> intent() {
    return {"say hello",
            {{"twelve letters", [](const auto& t) { return t.size() == 12; }},
             {"only the alphabet",
              [](const auto& t) { return t.find_first_not_of(ABC) == t.npos; }}},
            {{"misses", [](const auto& t, int) { return misses(t); }}}};
}

// Blind: it knows the alphabet and nothing else.
class OneLetter : public sis::Maker<std::string> {
public:
    std::string suppose(const std::string& body, const std::string&, sis::Rng& rng) override {
        at = rng.below(body.size());
        letter = rng.pick(ABC);
        return std::to_string(at) + ":" + (letter == ' ' ? '_' : letter);
    }

    std::string build(const std::string& body, const std::string&) override {
        std::string child = body;
        child[at] = letter;
        return child;
    }

private:
    std::size_t at = 0;
    char letter = ' ';
};

// A life in a folder: two plain files, `body` and `ledger`. It returns the
// number of attempts that the ledger knows, and the body.
inline std::pair<std::size_t, std::string> live(const std::filesystem::path& folder,
                                                int cycles) {
    std::filesystem::create_directories(folder);
    std::string body = SEED;
    if (std::ifstream file(folder / "body", std::ios::binary); file)
        body.assign(std::istreambuf_iterator<char>(file), {});
    OneLetter maker;
    sis::Loop<std::string> loop(
        {intent()}, {cycles * 4},
        [](const auto&, const auto& now) { return now.size() <= 64; },
        maker, body, sis::Ledger(folder / "ledger"));
    loop.run();
    std::ofstream(folder / "body", std::ios::binary) << loop.body;
    return {loop.ledger.lines.size() - 1, loop.body};
}

}  // namespace letters
