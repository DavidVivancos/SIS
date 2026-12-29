// The programs say what happens. The book says why.
#pragma once
#include <cstdio>

namespace sis {

inline constexpr const char* BOOK = "https://sisloop.com";

// The last line of every experiment.
inline void reason(const char* section) {
    std::printf("\nWhy? Section %s of the book: %s\n", section, BOOK);
}

}  // namespace sis
