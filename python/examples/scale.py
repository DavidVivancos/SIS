"""What does a change cost in a very large body? Section 8.3.

A body of many cells, sixty-four to a parent. We change one cell and count
how many judgements are needed, in two ways."""
import pathlib
import sys
import time

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from sis import digest, reason
from sis.theory import depth

BRANCH, CELL = 64, 4096


class Tree:
    """Level 0 holds the cells; every level above holds the contracts."""

    def __init__(self, cells):
        self.levels = [[digest(f"cell {i}") for i in range(cells)]]
        self.judged = 0
        while len(self.levels[-1]) > 1:
            below = self.levels[-1]
            self.levels.append([self.judge(below[i:i + BRANCH])
                                for i in range(0, len(below), BRANCH)])

    def judge(self, parts):
        self.judged += 1            # one contract checked
        return digest("".join(parts))

    def judge_everything(self):
        """The careless way: something changed, so check it all."""
        self.judged = len(self.levels[0])
        for up in range(1, len(self.levels)):
            below = self.levels[up - 1]
            for i in range(len(self.levels[up])):
                self.judge(below[i * BRANCH:(i + 1) * BRANCH])
        return self.judged

    def change(self, cell, content):
        """The careful way: only the path from the cell to the root."""
        self.judged = 1
        self.levels[0][cell] = digest(content)
        for up in range(1, len(self.levels)):
            cell //= BRANCH
            below = self.levels[up - 1]
            self.levels[up][cell] = self.judge(
                below[cell * BRANCH:(cell + 1) * BRANCH])
        return self.judged


def words(size):
    for unit in ("bytes", "KB", "MB", "GB", "TB"):
        if size < 1024 or unit == "TB":
            return f"{size:.0f} {unit}"
        size /= 1024


if __name__ == "__main__":
    print("body      cells   levels   all    path   time all   time path")
    for cells in (1, 64, 4096, 262144):
        tree = Tree(cells)
        t0 = time.perf_counter()
        everything = tree.judge_everything()
        t1 = time.perf_counter()
        path = tree.change(cells // 2, "new content")
        t2 = time.perf_counter()
        size = cells * CELL
        print(f"{words(size):8s} {cells:7d}   {depth(size)}   {everything:7d}   "
              f"{path:3d}   {1e3 * (t1 - t0):7.2f} ms  {1e3 * (t2 - t1):6.3f} ms")
    for size in (2 ** 36, 2 ** 42):
        print(f"{words(size):8s} {size // CELL:12,d} cells, "
              f"{depth(size)} levels, path of {depth(size) + 1} judgements")
    reason("8.3")
