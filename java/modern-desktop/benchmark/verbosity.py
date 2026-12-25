"""Counts the lines that each lab needs for the same two windows, without blank lines, comments, imports and packages.

"screen" is the monitor, "glue" is the part of it that only exists because the library lacks something (bindings,
text, curves) and "preferences" is the window with the standard components.
"""
import json
import re
import sys
from pathlib import Path

DEMO = Path(__file__).resolve().parent.parent
SHARED = {"swing": "swing-view", "javafx": "javafx-view", "swt": "swt-view"}
GLUE = {"Sdl.java", "Atlas.java", "Canvas.java", "Pango.java"}
KINDS = {".java", ".kt", ".css", ".js", ".html"}


def lines(file):
    text = re.sub(r"/\*.*?\*/|<!--.*?-->", "", file.read_text(), flags=re.S)
    kept = (line.strip() for line in text.splitlines())
    return sum(1 for line in kept if line and not re.match(r"//|(import|package) ", line))


def sources(folder):
    return [file for file in (folder / "src/main").rglob("*") if file.suffix in KINDS]


def count(lab):
    toolkit = lab.split("-")[0]
    files = sources(DEMO / "labs" / lab)
    if toolkit in SHARED:
        files += sources(DEMO / "shared" / SHARED[toolkit])
    result = {"screen": 0, "glue": 0, "preferences": 0}
    for file in files:
        preferences = file.stem.endswith("Preferences")
        result["preferences" if preferences else "glue" if file.name in GLUE else "screen"] += lines(file)
    return result


results = {folder.name: count(folder.name) for folder in sorted((DEMO / "labs").iterdir()) if (folder / "src").exists()}
for lab, result in results.items():
    print(f"{lab:16}" + "".join(f"{name} {value:4}   " for name, value in result.items()))
if len(sys.argv) > 1:
    Path(sys.argv[1]).write_text(json.dumps(results, indent=2) + "\n")
