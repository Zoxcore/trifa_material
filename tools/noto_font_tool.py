#!/usr/bin/env python3
"""
Helper for tools/update_noto_fonts.sh (needs: pip install fonttools)

  noto_font_tool.py info FONT...
        print version / glyph counts of fonts

  noto_font_tool.py strip-emoji IN.ttf OUT.ttf [--keep-space] [--remove CP ...]
        make "Noto-COLRv1_normal_chars_removed.ttf" from "Noto-COLRv1.ttf":
        remove all "normal" characters (SPACE, digits, '#', '*', (c), (r), ...)
        so that the font contains ONLY emojis, and the text renderer falls back
        to the regular text font for everything else.

  noto_font_tool.py instance VARIABLE.ttf OUT.ttf --wght 400
        make a static NotoSans-*.ttf from the Noto Sans variable font

  noto_font_tool.py check FONT --require TABLE [--require TABLE ...]
        exit != 0 if FONT is not a loadable font with the given tables
"""

import argparse
import sys

try:
    from fontTools import subset
    from fontTools.ttLib import TTFont
except ImportError:
    sys.exit("fonttools is missing, install it with:  pip install fonttools")

# "normal" characters that must never be taken from the emoji font:
# everything in Basic Latin + Latin-1 (SPACE, '#', '*', '0'-'9', COPYRIGHT, REGISTERED ...)
NORMAL_CHARS = set(range(0x0000, 0x0100))
# U+20E3 COMBINING ENCLOSING KEYCAP is only useful together with digits/#/*
# from the same font, and those are removed.
NORMAL_CHARS.add(0x20E3)
# these are needed to build emoji sequences, never remove them
SEQUENCE_CHARS = {0x200D, 0xFE0E, 0xFE0F} | set(range(0xE0020, 0xE0080))


def all_codepoints(font):
    cps = set()
    for table in font["cmap"].tables:
        if table.format == 14:
            for records in table.uvsDict.values():
                cps.update(cp for cp, _ in records)
        else:
            cps.update(table.cmap.keys())
    return cps


def count_ligatures(font):
    if "GSUB" not in font:
        return 0
    count = 0
    for lookup in font["GSUB"].table.LookupList.Lookup:
        for st in lookup.SubTable:
            st = getattr(st, "ExtSubTable", st)
            if getattr(st, "ligatures", None):
                count += sum(len(v) for v in st.ligatures.values())
    return count


def version_of(font):
    return font["name"].getDebugName(5) or "?"


def cmd_info(args):
    for path in args.fonts:
        font = TTFont(path, lazy=True)
        color = [t for t in ("COLR", "CBDT", "SVG ", "sbix") if t in font]
        print("%s\n    %s\n    glyphs=%d codepoints=%d sequences(GSUB)=%d color=%s" % (
            path, version_of(font), len(font.getGlyphOrder()),
            len(all_codepoints(font)), count_ligatures(font),
            ",".join(color) or "-"))


def cmd_check(args):
    font = TTFont(args.font, lazy=True)
    missing = [t for t in args.require if t not in font]
    if missing:
        sys.exit("%s: missing table(s): %s" % (args.font, ", ".join(missing)))
    if len(font.getBestCmap() or {}) < args.min_codepoints:
        sys.exit("%s: less than %d mapped characters" % (args.font, args.min_codepoints))


def cmd_strip_emoji(args):
    font = TTFont(args.input)
    if "COLR" not in font:
        sys.exit("%s has no COLR table, expected Noto-COLRv1.ttf" % args.input)

    remove = set(NORMAL_CHARS)
    remove.update(int(cp, 16) for cp in args.remove)
    if args.keep_space:
        remove.discard(0x20)
    remove -= SEQUENCE_CHARS

    before = all_codepoints(font)
    keep = before - remove
    ligs_before = count_ligatures(font)
    glyphs_before = len(font.getGlyphOrder())

    options = subset.Options()
    options.layout_features = ["*"]      # keep GSUB: flags, skin tones, ZWJ sequences
    options.layout_scripts = ["*"]
    options.name_IDs = ["*"]
    options.name_languages = ["*"]
    options.name_legacy = True
    options.legacy_cmap = True
    options.symbol_cmap = True
    options.glyph_names = True
    options.notdef_glyph = True
    options.notdef_outline = True
    options.recommended_glyphs = False   # would bring back "space"
    options.prune_unicode_ranges = True
    options.recalc_timestamp = False
    options.drop_tables = []

    subsetter = subset.Subsetter(options)
    subsetter.populate(unicodes=keep)
    subsetter.subset(font)
    font.recalcTimestamp = False         # same input -> same output file
    font.save(args.output)

    # ---- verify the result ----
    out = TTFont(args.output)
    after = all_codepoints(out)
    still_there = sorted(after & remove)
    lost = sorted(keep - after)
    if still_there:
        sys.exit("ERROR: not removed: " + " ".join("U+%04X" % c for c in still_there))
    if lost:
        sys.exit("ERROR: emojis got lost: " + " ".join("U+%04X" % c for c in lost))
    for tag in ("COLR", "CPAL", "GSUB"):
        if tag in font and tag not in out:
            sys.exit("ERROR: table %s got lost" % tag)

    print("source        : %s" % version_of(out))
    print("removed chars : " + " ".join("U+%04X" % c for c in sorted(before & remove)))
    print("characters    : %d -> %d" % (len(before), len(after)))
    print("glyphs        : %d -> %d" % (glyphs_before, len(out.getGlyphOrder())))
    print("sequences     : %d -> %d   (keycap sequences need digits, so they are gone)" % (
        ligs_before, count_ligatures(out)))


def cmd_instance(args):
    from fontTools.varLib import instancer

    font = TTFont(args.input)
    if "fvar" not in font:
        sys.exit("%s is not a variable font" % args.input)
    location = {}
    for axis in font["fvar"].axes:
        if axis.axisTag == "wght":
            location["wght"] = float(args.wght)
        else:
            location[axis.axisTag] = axis.defaultValue
    static = instancer.instantiateVariableFont(font, location, updateFontNames=True)
    static.recalcTimestamp = False
    static.save(args.output)
    out = TTFont(args.output, lazy=True)
    if "fvar" in out or out["OS/2"].usWeightClass != int(args.wght):
        sys.exit("ERROR: instancing %s failed" % args.output)
    print("%s: %s weight=%d" % (args.output, version_of(out), out["OS/2"].usWeightClass))


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="cmd", required=True)

    p = sub.add_parser("info")
    p.add_argument("fonts", nargs="+")
    p.set_defaults(func=cmd_info)

    p = sub.add_parser("check")
    p.add_argument("font")
    p.add_argument("--require", action="append", default=[])
    p.add_argument("--min-codepoints", type=int, default=1000)
    p.set_defaults(func=cmd_check)

    p = sub.add_parser("strip-emoji")
    p.add_argument("input")
    p.add_argument("output")
    p.add_argument("--keep-space", action="store_true",
                   help="keep U+0020 SPACE in the emoji font")
    p.add_argument("--remove", nargs="*", default=[], metavar="HEX",
                   help="more codepoints to remove, e.g. --remove 2122 203C 2049")
    p.set_defaults(func=cmd_strip_emoji)

    p = sub.add_parser("instance")
    p.add_argument("input")
    p.add_argument("output")
    p.add_argument("--wght", required=True, type=int)
    p.set_defaults(func=cmd_instance)

    args = parser.parse_args()
    args.func(args)


if __name__ == "__main__":
    main()
