"""Starts each application on a hidden desktop and measures when its window is visible and how much memory it uses.

    measure.py [--runs 10] [--mode jvm,aot,native] [--out results.json] [lab ...]
    measure.py --picture <folder> [lab ...]
"""
import argparse
import json
import os
import re
import signal
import statistics
import subprocess
import tempfile
import time
from pathlib import Path

from stage import Stage

DEMO = Path(__file__).resolve().parent.parent
HEAP = "-Xmx256m"
SETTLE_SECONDS = 3
LIMIT_SECONDS = 30


def jar(lab):
    quarkus = DEMO / "labs" / lab / "target/quarkus-app/quarkus-run.jar"
    return quarkus if quarkus.exists() else DEMO / "labs" / lab / "target/app.jar"


def java(lab, *options):
    return [f"{os.environ['JAVA_HOME']}/bin/java", HEAP, *options, "-jar", str(jar(lab))]


def command(lab, mode):
    target = DEMO / "labs" / lab / "target"
    if mode == "native":
        return [str(target / "app"), HEAP]
    return java(lab, f"-XX:AOTCache={target / 'app.aot'}") if mode == "aot" else java(lab)


def train(stage, lab):
    """The run that fills the AOT cache of the JVM. The application closes itself."""
    cache = DEMO / "labs" / lab / "target/app.aot"
    cache.unlink(missing_ok=True)
    subprocess.run(java(lab, f"-XX:AOTCacheOutput={cache}"), env=stage.env | {"DEMO_EXIT_AFTER_MS": "3000"},
                   cwd=DEMO / "labs" / lab, check=True, timeout=120, capture_output=True)


def tree(pid):
    children = Path(f"/proc/{pid}/task/{pid}/children")
    return [pid] + [p for child in children.read_text().split() for p in tree(int(child))] if children.exists() else []


def memory_mb(pid):
    totals = {"Rss": 0, "Pss": 0}
    for process in tree(pid):
        rollup = Path(f"/proc/{process}/smaps_rollup").read_text()
        for name in totals:
            totals[name] += int(re.search(rf"^{name}:\s+(\d+)", rollup, re.M)[1]) / 1024
    return totals["Rss"], totals["Pss"]


def run(stage, lab, mode, picture=None):
    with tempfile.TemporaryFile("w+") as output:
        start = time.time()
        app = subprocess.Popen(command(lab, mode), env=stage.env, cwd=DEMO / "labs" / lab, stdout=output, stderr=output,
                               start_new_session=True)
        try:
            while not stage.button_is_visible():
                if app.poll() is not None or time.time() - start > LIMIT_SECONDS:
                    output.seek(0)
                    stage.picture(Path(tempfile.gettempdir()) / f"no-window-{lab}.png")
                    raise RuntimeError(f"{lab} ({mode}) showed no window:\n{output.read()[-3000:]}")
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
                app.wait(20)
        while stage.button_is_visible():
            time.sleep(0.05)
    return {"visible_ms": (visible - start) * 1000, "painted_ms": int(told[1]) - start * 1000 if told else None,
            "rss_mb": rss, "pss_mb": pss}


def summary(samples):
    result = {}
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
    labs = args.labs or sorted(folder.parent.name for folder in DEMO.glob("labs/*/target") if jar(folder.parent.name).exists())
    results = json.loads(args.out.read_text()) if args.out and args.out.exists() else {}
    with Stage() as stage:
        for lab in labs:
            for mode in args.mode.split(","):
                if args.picture:
                    args.picture.mkdir(parents=True, exist_ok=True)
                    run(stage, lab, mode, args.picture / f"{lab}.png")
                    continue
                if mode == "aot":
                    train(stage, lab)
                run(stage, lab, mode)
                result = summary([run(stage, lab, mode) for _ in range(args.runs)])
                results.setdefault(lab, {})[mode] = result
                print(lab, mode, json.dumps(result), flush=True)
    if args.out:
        args.out.write_text(json.dumps(results, indent=2, sort_keys=True) + "\n")


if __name__ == "__main__":
    main()
