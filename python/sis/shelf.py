"""The shelf: every body that ever entered, kept by name. The way back."""
import ast
import pathlib

from .ledger import name


class Shelf:
    """In memory, any body. In a folder, texts, numbers and lists of them,
    written as plain text: to open a file must never mean to run it."""

    def __init__(self, folder=None):
        self.folder = pathlib.Path(folder) if folder else None
        self.bodies = {}
        if self.folder:
            self.folder.mkdir(parents=True, exist_ok=True)

    def keep(self, body):
        """Put a body on the shelf and hand it back."""
        self.bodies[name(body)] = body
        if self.folder:
            (self.folder / name(body)).write_text(repr(body), "utf-8")
        return body

    def fetch(self, which):
        """The body with this name, or None if it was never kept."""
        if which not in self.bodies and self.folder:
            place = self.folder / which
            if place.exists():
                try:
                    body = ast.literal_eval(place.read_text("utf-8"))
                except (ValueError, SyntaxError):
                    return None                         # not a body at all
                if name(body) == which:                 # never trust a label
                    self.bodies[which] = body
        return self.bodies.get(which)
