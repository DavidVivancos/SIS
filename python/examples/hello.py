# hello.py - a program that learns to say hello
import random, sys

BODY = "zqjx mwvkp f"                 # body: the loop grows this

WANT = "hello, world"                 # intent: what we want
ABC = " ,abcdefghijklmnopqrstuvwxyz"

def misses(text):                     # judge: fewer is better
    return sum(a != b for a, b in zip(text, WANT))

def propose(text):                    # maker: blind, one letter
    i = random.randrange(len(text))
    return text[:i] + random.choice(ABC) + text[i + 1:]

budget = int(sys.argv[1])             # budget: how many tries
best = BODY
for n in range(budget):
    child = propose(best)
    if misses(child) < misses(best):  # decide
        best = child

line = 'BODY = "%s"'                  # boundary: this line only
me = open(__file__).read()
me = me.replace(line % BODY, line % best, 1)
open(__file__, "w").write(me)
log = open("hello.ledger", "a")       # ledger: what happened
log.write("%d tries: %s -> %s\n" % (budget, BODY, best))
print(best)
