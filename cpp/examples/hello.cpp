// hello.cpp - a program that learns to say hello
//             g++ -o hello examples/hello.cpp && ./hello 200
#include <fstream>
#include <iostream>
#include <iterator>
#include <random>
#include <string>

const std::string BODY = "zqjx mwvkp f";    // body: the loop grows this

const std::string WANT = "hello, world";    // intent: what we want
const std::string ABC = " ,abcdefghijklmnopqrstuvwxyz";
std::random_device dice;

int misses(const std::string& text) {       // judge: fewer is better
    int count = 0;
    for (std::size_t i = 0; i < WANT.size(); i++) count += text[i] != WANT[i];
    return count;
}

std::string propose(std::string text) {     // maker: blind, one letter
    text[dice() % text.size()] = ABC[dice() % ABC.size()];
    return text;
}

int main(int argc, char** argv) {
    int budget = argc > 1 ? std::stoi(argv[1]) : 0;     // budget: how many tries
    std::string best = BODY;
    for (int n = 0; n < budget; n++) {
        std::string child = propose(best);
        if (misses(child) < misses(best)) best = child; // decide
    }

    std::ifstream source(__FILE__, std::ios::binary);
    std::string me((std::istreambuf_iterator<char>(source)), {});
    std::string line = "BODY = \"";                     // boundary: this line only
    auto at = me.find(line + BODY);
    if (at == std::string::npos) {
        std::cerr << "my source is not the one I was made from: compile it again\n";
        return 1;
    }
    me.replace(at + line.size(), BODY.size(), best);
    source.close();
    std::ofstream(__FILE__, std::ios::binary) << me;
    std::ofstream("hello.ledger", std::ios::app)        // ledger: what happened
        << budget << " tries: " << BODY << " -> " << best << "\n";
    std::cout << best << "\n";
}
