"""Starts each application on a hidden desktop and measures when its window is visible and how much memory it uses.

Each lab is copied to the temporary folder first, which should be in memory, so that the disk is not part of the result.

    measure.py [--runs 10] [--mode jvm,aot,native] [--out results.json] [lab ...]
    measure.py --picture <folder> [lab ...]
"""
import argparse
import json
import os
import re
import shutil
import signal
import statistics
import subprocess
import sys
import tempfile
import time
from pathlib import Path

from stage import Stage

DEMO = Path(__file__).resolve().parent.parent
HEAP = "-Xmx256m"
SETTLE_SECONDS = 3
LIMIT_SECONDS = 15
LOST_WINDOWS = 5


def packaged(lab):
    """What the build of a lab left to run: the folder of Quarkus, or a jar with its libraries, and maybe an executable
    with the native libraries of the JDK next to it."""
    target = DEMO / "labs" / lab / "target"
    names = ["quarkus-app"] if (target / "quarkus-app").exists() else ["app.jar", "lib"]
    return [target / name for name in names if (target / name).exists()] + [*target.glob("*-runner"), *target.glob("*.so")]


class NoWindow(Exception):
    pass


class Copy:
    """One lab in the temporary folder."""

    def __init__(self, lab):
        self.lab = lab

    def __enter__(self):
        self.folder = Path(tempfile.mkdtemp(prefix=f"{self.lab}-"))
        for file in packaged(self.lab):
            if file.is_dir():
                shutil.copytree(file, self.folder / file.name)
            else:
                shutil.copy2(file, self.folder)
        quarkus = self.folder / "quarkus-app/quarkus-run.jar"
        self.jar = quarkus if quarkus.exists() else self.folder / "app.jar"
        self.cache = self.folder / "app.aot"
        return self

    def __exit__(self, *_):
        shutil.rmtree(self.folder)

    def command(self, mode):
        if mode == "native":
            return [str(next(self.folder.glob("*-runner"))), HEAP]
        options = [f"-XX:AOTCache={self.cache}"] if mode == "aot" else []
        return self._java(*options)

    def train(self, stage):
        """The run that fills the AOT cache of the JVM. The application closes itself."""
        subprocess.run(self._java(f"-XX:AOTCacheOutput={self.cache}"), env=stage.env | {"DEMO_EXIT_AFTER_MS": "3000"},
                       cwd=self.folder, check=True, timeout=120, capture_output=True)

    def _java(self, *options):
        return [f"{os.environ['JAVA_HOME']}/bin/java", HEAP, *options, "-jar", str(self.jar)]


def tree(pid):
    """Linux lists the children of a process by the thread that started them, and in a JVM that is rarely the main one."""
    processes = [pid]
    for thread in Path(f"/proc/{pid}/task").glob("*/children"):
        try:
            children = thread.read_text().split()
        except (FileNotFoundError, ProcessLookupError):
            continue
        for child in children:
            processes += tree(int(child))
    return processes


def memory_mb(pid):
    """The whole tree: an embedded browser runs in several processes. PSS counts the pages that they share only once."""
    totals = {"Rss": 0, "Pss": 0}
    for process in tree(pid):
        rollup = Path(f"/proc/{process}/smaps_rollup").read_text()
        for name in totals:
            totals[name] += int(re.search(rf"^{name}:\s+(\d+)", rollup, re.M)[1]) / 1024
    return totals["Rss"], totals["Pss"]


def run(stage, copy, mode, picture=None):
    lab = copy.lab
    with tempfile.TemporaryFile("w+") as output:
        start = time.time()
        app = subprocess.Popen(copy.command(mode), env=stage.env, cwd=copy.folder, stdout=output, stderr=output,
                               start_new_session=True)
        try:
            while not stage.button_is_visible():
                if app.poll() is not None or time.time() - start > LIMIT_SECONDS:
                    output.seek(0)
                    stage.picture(Path(tempfile.gettempdir()) / f"no-window-{lab}.png")
                    raise NoWindow(f"{lab} ({mode}) showed no window:\n{output.read()[-3000:]}")
            visible = time.time()
            time.sleep(SETTLE_SECONDS)
            rss, pss = memory_mb(app.pid)
            if picture:
                stage.picture(picture)
            output.seek(0)
            told = re.search(r"first frame at (\d+)", output.read())
        finally:
            if app.poll() is None:
                os.killpg(app.pid, signal.SIGTERM)
                try:
                    app.wait(10)
                except subprocess.TimeoutExpired:
                    os.killpg(app.pid, signal.SIGKILL)
                    app.wait()
        while stage.button_is_visible():
            time.sleep(0.05)
    return {"visible_ms": (visible - start) * 1000, "painted_ms": int(told[1]) - start * 1000 if told else None,
            "rss_mb": rss, "pss_mb": pss}


def repeat(stage, copy, mode, runs):
    """Sometimes the hidden desktop never receives the window of an X11 application. The cause is not known.
    That run has no time to report, so it is done again, and the result tells how many there were."""
    samples, lost = [], 0
    while len(samples) < runs:
        try:
            samples.append(run(stage, copy, mode))
        except NoWindow:
            lost += 1
            if lost > LOST_WINDOWS:
                raise
    return samples, lost


def summary(samples, lost):
    result = {"lost_windows": lost}
    for name in samples[0]:
        values = [sample[name] for sample in samples if sample[name] is not None]
        if values:
            result[name] = {"median": round(statistics.median(values)), "min": round(min(values)), "max": round(max(values))}
    return result


def main():
    cli = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    cli.add_argument("labs", nargs="*")
    cli.add_argument("--runs", type=int, default=10)
    cli.add_argument("--mode", default="jvm")
    cli.add_argument("--out", type=Path)
    cli.add_argument("--picture", type=Path)
    args = cli.parse_args()
    labs = args.labs or sorted(folder.parent.name for folder in DEMO.glob("labs/*/target") if packaged(folder.parent.name))
    results = json.loads(args.out.read_text()) if args.out and args.out.exists() else {}
    signal.signal(signal.SIGTERM, lambda *_: sys.exit("stopped"))
    with Stage() as stage:
        for lab in labs:
            with Copy(lab) as copy:
                if args.picture:
                    args.picture.mkdir(parents=True, exist_ok=True)
                    run(stage, copy, "jvm", args.picture / f"{lab}.png")
                    continue
                for mode in args.mode.split(","):
                    if mode == "aot":
                        copy.train(stage)
                    repeat(stage, copy, mode, 1)
                    result = summary(*repeat(stage, copy, mode, args.runs))
                    results.setdefault(lab, {})[mode] = result
                    print(lab, mode, json.dumps(result), flush=True)
    if args.out:
        args.out.write_text(json.dumps(results, indent=2, sort_keys=True) + "\n")


if __name__ == "__main__":
    main()
