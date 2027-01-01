#!/usr/bin/env python3
"""白い熊 地図: every row the UI page builds by hand must be in the search index (ChizuSearch.ROWS).

Run from the repository root; prints what is missing and fails when something is."""
import re, sys

P = "OsmAnd/src/net/osmand/plus/chizu/"
page = open(P + "ChizuUiFragment.java", encoding="utf-8").read()
index = open(P + "ChizuSearch.java", encoding="utf-8").read()
listed = set(re.findall(r"R\.string\.(chizu_\w+)", index))
rows = set()
for call in ("addSwitchRow", "addSliderRow", "addPillRow", "stackedLabels", "itemLabel"):
    for m in re.finditer(call + r"\((.{0,260}?)(?:, \d,|\)\);|->)", page, re.S):
        rows.update(re.findall(r"R\.string\.(chizu_\w+)", m.group(1)))
missing = sorted(rows - listed - {"chizu_app_settings", "chizu_app_settings_descr", "chizu_about_source", "chizu_about_repository"})
print(len(rows), "strings of rows on the page;", "missing in the index:" if missing else "all are in the index.", *missing)
sys.exit(bool(missing))
