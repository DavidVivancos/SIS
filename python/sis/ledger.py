"""The ledger: one line per attempt, append only, chained by hash.

    n <tab> mark <tab> parent <tab> child <tab> gain <tab> cost <tab> why <tab> link

mark is one of   =  genesis    +  accepted    -  rejected
                 !  broke an invariant or left the boundary
                 <  rollback   z  rest
"""
import hashlib
import pathlib


def digest(data):
    if not isinstance(data, (bytes, str)):
        data = repr(data)
    if isinstance(data, str):
        data = data.encode("utf-8")
    return hashlib.sha256(data).hexdigest()


def name(body):
    """Bodies are known by their content, never by a version number."""
    return digest(body)[:12]


class Ledger:
    def __init__(self, path=None):
        self.path = pathlib.Path(path) if path else None
        self.lines = []
        if self.path and self.path.exists():
            self.lines = self.path.read_text("utf-8").splitlines()
            self.verify()

    def __len__(self):
        return len(self.lines)

    def last_link(self):
        return self.lines[-1].rsplit("\t", 1)[1] if self.lines else "0" * 16

    def seed(self):
        """The past seeds the future: any loop can be replayed from here."""
        return int(self.last_link(), 16)

    def remember(self, mark, parent, child, gain, cost, why):
        why = " ".join(str(why).split())
        line = "\t".join([str(len(self.lines)), mark, parent, child,
                          f"{gain:+.6f}", str(int(cost)), why])
        line += "\t" + digest(self.last_link() + "\n" + line)[:16]
        self.lines.append(line)
        if self.path:
            with self.path.open("a", encoding="utf-8", newline="\n") as f:
                f.write(line + "\n")
        return line

    def entries(self):
        for line in self.lines:
            n, mark, parent, child, gain, cost, why, link = line.split("\t")
            yield dict(n=int(n), mark=mark, parent=parent, child=child,
                       gain=float(gain), cost=int(cost), why=why, link=link)

    def current(self):
        """The name of the body that should be alive now."""
        for entry in reversed(list(self.entries())):
            if entry["mark"] in "=+<":
                return entry["child"]
        return None

    def tried(self, parent, child):
        """Has this exact step been refused, or taken and then undone?"""
        return any((e["mark"] in "-!" and (e["parent"], e["child"])
                    == (parent, child))
                   or (e["mark"] == "<" and (e["child"], e["parent"])
                       == (parent, child)) for e in self.entries())

    def verify(self):
        """Recompute every link. One altered byte breaks the chain."""
        link = "0" * 16
        for n, line in enumerate(self.lines):
            text, found = line.rsplit("\t", 1)
            link = digest(link + "\n" + text)[:16]
            if link != found:
                raise ValueError(f"ledger broken at entry {n}")
        return True
