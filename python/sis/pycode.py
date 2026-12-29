"""Bodies that are source code: run them with a step limit, edit them blindly.

This runs the child inside our own process. It is enough for a blind maker that
can only rearrange a small program of ours. A child written by anybody else
needs a real wall: another process, without files, network or keys."""
import ast
import sys


class TooLong(Exception):
    pass


def run_counted(source, call, data, limit=5000):
    """Run `call(data)` from `source`; return (result, lines executed)."""
    count = 0

    def watch(frame, event, arg):
        nonlocal count
        if frame.f_code.co_filename != "<body>":
            return None
        if event == "line":
            count += 1
            if count > limit:
                raise TooLong()
        return watch

    space = {}
    exec(compile(source, "<body>", "exec"), space)
    before = sys.gettrace()
    sys.settrace(watch)
    try:
        result = space[call](data)
    finally:
        sys.settrace(before)
    return result, count


def blocks(tree):
    """Every list of statements in the program."""
    for node in ast.walk(tree):
        for field in ("body", "orelse"):
            block = getattr(node, field, None)
            if isinstance(block, list) and block and isinstance(block[0], ast.stmt):
                if not isinstance(node, ast.Module):
                    yield block


FLIPS = {ast.Lt: ast.LtE, ast.LtE: ast.Lt, ast.Gt: ast.GtE, ast.GtE: ast.Gt,
         ast.Eq: ast.NotEq, ast.NotEq: ast.Eq}


def edit(source, rng):
    """One blind edit of a program. Returns (new source, what was done)."""
    tree = ast.parse(source)
    kind = rng.pick(["delete", "unwrap", "swap", "number", "compare", "name"])
    block = rng.pick(list(blocks(tree)))
    at = rng.below(len(block))
    old = ast.unparse(block[at]).splitlines()[0]
    if kind == "delete":
        block[at:at + 1] = [] if len(block) > 1 else [ast.Pass()]
        return ast.unparse(tree), f"delete: {old}"
    if kind == "unwrap" and hasattr(block[at], "body"):
        block[at:at + 1] = block[at].body
        return ast.unparse(tree), f"unwrap: {old}"
    if kind == "swap" and at + 1 < len(block):
        block[at], block[at + 1] = block[at + 1], block[at]
        return ast.unparse(tree), f"swap: {old}"
    nodes = [n for n in ast.walk(tree)
             if (kind == "number" and isinstance(n, ast.Constant)
                 and isinstance(n.value, int))
             or (kind == "compare" and isinstance(n, ast.Compare)
                 and type(n.ops[0]) in FLIPS)
             or (kind == "name" and isinstance(n, ast.Name)
                 and isinstance(n.ctx, ast.Load))]
    if not nodes:
        return source, "nothing to do"
    node = rng.pick(nodes)
    if kind == "number":
        was, node.value = node.value, node.value + rng.pick([-1, 1])
        return ast.unparse(tree), f"number: {was} to {node.value}"
    if kind == "compare":
        node.ops[0] = FLIPS[type(node.ops[0])]()
        return ast.unparse(tree), f"compare: now {ast.unparse(node)}"
    names = sorted({n.id for n in ast.walk(tree) if isinstance(n, ast.Name)})
    was, node.id = node.id, rng.pick(names)
    return ast.unparse(tree), f"name: {was} to {node.id}"
