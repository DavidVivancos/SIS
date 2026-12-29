"""The budget: what the loop may spend. The unit is yours to choose:
tokens, joules, seconds, coins, minutes of a person's attention."""


class Budget:
    def __init__(self, units, per_cycle=None, reserve=0):
        self.units = units              # what is left
        self.per_cycle = per_cycle      # no single idea may cost more
        self.reserve = reserve          # never spent: it pays for the way back
        self.spent = 0

    def allows(self, cost=1):
        if self.per_cycle is not None and cost > self.per_cycle:
            return False
        return self.units - cost >= self.reserve

    def spend(self, cost):
        self.units -= cost
        self.spent += cost

    def earn(self, income):
        self.units += income
