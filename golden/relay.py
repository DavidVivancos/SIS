"""One life in five languages. Section 2.6.

Each language does its part of the same 800 attempts, from the two files that
the one before has left. In the end the ledger must be the golden one, byte by
byte. The languages that you have not built only watch.

    python golden/relay.py"""
import pathlib
import subprocess
import sys
import tempfile

ROOT = pathlib.Path(__file__).resolve().parents[1]


def built(*places):
    """The first of these programs that exists."""
    for place in places:
        for name in (place, place + ".exe"):
            if (ROOT / name).exists():
                return [str(ROOT / name)]
    return None


def java():
    ready = (ROOT / "java/build/examples/HelloLoop.class").exists()
    return ["java", "-cp", str(ROOT / "java/build"), "examples.HelloLoop"] if ready else None


RUNNERS = {
    "Python": [sys.executable, str(ROOT / "python/examples/hello_loop.py")],
    "Rust": built("rust/target/release/hello"),
    "C++": built("cpp/build/hello_loop", "cpp/build/Release/hello_loop"),
    "Java": java(),
    "Assembly": built("asm/build/hello_loop"),
}


def relay(attempts=800, legs=10):
    team = [name for name, command in RUNNERS.items() if command]
    for name in RUNNERS:
        if name not in team:
            print(f"{name:9s} is not built, and watches")
    with tempfile.TemporaryDirectory() as folder:
        for leg in range(legs):
            name = team[leg % len(team)]
            done = subprocess.run(RUNNERS[name] + [folder, str(attempts // legs)],
                                  capture_output=True, text=True)
            if done.returncode:
                raise SystemExit(f"{name} fell: {done.stderr}")
            print(f"{name:9s} {done.stdout.splitlines()[0]}")
        mine = (pathlib.Path(folder) / "ledger").read_bytes()
    return mine == (ROOT / "golden/hello.ledger").read_bytes()


if __name__ == "__main__":
    if not relay():
        raise SystemExit("this life is not the one in the book")
    print("the same 801 lines, byte by byte")
