"""Cuts the three fonts of the screen out of the variable Recursive (https://www.recursive.design, OFL 1.1).

Usage: uv run --with fonttools --with brotli scripts/fonts.py <variable font> shared/monitor/src/main/resources/fonts
"""
import sys

from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

CUTS = {
    "regular": ("Recursive Demo", {"MONO": 0, "CASL": 0, "wght": 450, "slnt": 0, "CRSV": 0.5}),
    "bold": ("Recursive Demo Bold", {"MONO": 0, "CASL": 0.5, "wght": 750, "slnt": 0, "CRSV": 0.5}),
    "mono": ("Recursive Demo Mono", {"MONO": 1, "CASL": 0, "wght": 500, "slnt": 0, "CRSV": 0.5}),
}

source, folder = sys.argv[1:]
for file, (family, axes) in CUTS.items():
    font = TTFont(source)
    font.flavor = None
    instantiateVariableFont(font, {axis.axisTag: axes[axis.axisTag] for axis in font["fvar"].axes}, inplace=True)
    options = subset.Options(name_IDs=["*"], layout_features=["kern", "mark"])
    subsetter = subset.Subsetter(options)
    subsetter.populate(unicodes=range(0x20, 0x7F))
    subsetter.subset(font)
    names = font["name"]
    names.names = [name for name in names.names if name.nameID in (0, 13, 14)]
    for name_id, text in {1: family, 2: "Regular", 3: family, 4: family, 6: family.replace(" ", "")}.items():
        names.setName(text, name_id, 3, 1, 0x409)
    font["OS/2"].usWeightClass = 400
    font["OS/2"].fsSelection = 0x40
    font["head"].macStyle = 0
    font.save(f"{folder}/{file}.ttf")
