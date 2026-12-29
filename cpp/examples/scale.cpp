// What does a change cost in a very large body? Section 8.3.
//
// A body of many cells, sixty-four to a parent. We change one cell and count
// how many judgements are needed, in two ways.
#include <algorithm>
#include <chrono>
#include <string>
#include <vector>

#include "sis/sis.hpp"

const std::size_t BRANCH = 64;
const double CELL = 4096;

// Level 0 holds the cells; every level above holds the contracts.
struct Tree {
    std::vector<std::vector<std::string>> levels;
    int judged = 0;

    explicit Tree(std::size_t cells) : levels(1) {
        for (std::size_t i = 0; i < cells; i++)
            levels[0].push_back(sis::digest("cell " + std::to_string(i)));
        while (levels.back().size() > 1) {
            std::size_t level = levels.size(), size = levels.back().size();
            levels.emplace_back();
            for (std::size_t i = 0; i * BRANCH < size; i++)
                levels[level].push_back(judge(level, i));
        }
    }

    std::string judge(std::size_t level, std::size_t at) {
        judged++;                               // one contract checked
        const auto& below = levels[level - 1];
        std::string parts;
        for (auto i = at * BRANCH; i < std::min((at + 1) * BRANCH, below.size()); i++)
            parts += below[i];
        return sis::digest(parts);
    }

    // The careless way: something changed, so check it all.
    int judge_everything() {
        judged = int(levels[0].size());
        for (std::size_t up = 1; up < levels.size(); up++)
            for (std::size_t i = 0; i < levels[up].size(); i++) judge(up, i);
        return judged;
    }

    // The careful way: only the path from the cell to the root.
    int change(std::size_t cell, const std::string& content) {
        judged = 1;
        levels[0][cell] = sis::digest(content);
        for (std::size_t up = 1; up < levels.size(); up++) {
            cell /= BRANCH;
            levels[up][cell] = judge(up, cell);
        }
        return judged;
    }
};

std::string words(double size) {
    const char* units[] = {"bytes", "KB", "MB", "GB", "TB"};
    int unit = 0;
    for (; size >= 1024 && unit < 4; size /= 1024) unit++;
    return sis::format("%.0f %s", size, units[unit]);
}

std::string commas(long long n) {
    std::string out = std::to_string(n);
    for (int at = int(out.size()) - 3; at > 0; at -= 3) out.insert(std::size_t(at), ",");
    return out;
}

int main() {
    using Clock = std::chrono::steady_clock;
    using Milliseconds = std::chrono::duration<double, std::milli>;
    std::puts("body      cells   levels   all    path   time all   time path");
    for (std::size_t cells : {1, 64, 4096, 262144}) {
        Tree tree(cells);
        auto t0 = Clock::now();
        int everything = tree.judge_everything();
        auto t1 = Clock::now();
        int path = tree.change(cells / 2, "new content");
        auto t2 = Clock::now();
        double size = double(cells) * CELL;
        std::printf("%-8s %7zu   %d   %7d   %3d   %7.2f ms  %6.3f ms\n",
                    words(size).c_str(), cells, sis::theory::depth(size), everything, path,
                    Milliseconds(t1 - t0).count(), Milliseconds(t2 - t1).count());
    }
    for (double size : {std::pow(2, 36), std::pow(2, 42)}) {
        int levels = sis::theory::depth(size);
        std::printf("%-8s %12s cells, %d levels, path of %d judgements\n",
                    words(size).c_str(), commas((long long)(size / CELL)).c_str(), levels,
                    levels + 1);
    }
    sis::reason("8.3");
}
