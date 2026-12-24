#!/usr/bin/env python3
#
# Checks the translation files in src/main/resources/strings/
#
#   tools/check_translations.py
#
# It prints every problem and ends with exit code 1 if there is one:
#
#   1. a key that is not in the English file trifa_material.properties
#      (a typo, or a text that was removed)
#   2. a key that is twice in one file
#   3. a text with {0} that has other {n} marks than the English text,
#      or that has a single quote ' (in such a text a single quote must
#      be written as two: '')
#   4. a text that is too wide for its place in the UI. The widest
#      allowed text per key is in tools/translation_limits.txt
#
# Keys that are not translated yet are only counted, that is no error:
# the app shows the English text for them.
#
import glob
import os
import re
import sys
import unicodedata

REPO_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
STRINGS_DIR = os.path.join(REPO_DIR, "src", "main", "resources", "strings")
BASE_FILE = os.path.join(STRINGS_DIR, "trifa_material.properties")
LIMITS_FILE = os.path.join(REPO_DIR, "tools", "translation_limits.txt")

# how wide a sign is, compared to a Latin letter
WIDTH_WIDE_SIGN = 2.0      # Chinese, Japanese, full width forms
WIDTH_TAMIL_LETTER = 1.5
WIDTH_CYRILLIC_LETTER = 1.1


def read_properties(path, problems):
    """returns {key: text}. Adds a problem for every key that is twice in the file"""
    texts = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if line.strip() == "" or line.lstrip().startswith("#"):
                continue
            if "=" not in line:
                continue
            key, text = line.split("=", 1)
            key = key.strip()
            if key in texts:
                problems.append(os.path.basename(path) + ": key is there twice: " + key)
            texts[key] = text
    return texts


def read_limits():
    limits = {}
    with open(LIMITS_FILE, encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if line == "" or line.startswith("#"):
                continue
            key, number = line.split("=", 1)
            limits[key.strip()] = float(number.strip())
    return limits


def text_width(text):
    """the width of a text in Latin letters"""
    width = 0.0
    for sign in text:
        category = unicodedata.category(sign)
        if category in ("Mn", "Mc", "Me", "Cf"):
            # HINT: marks that sit on another letter (accents, Tamil vowel signs)
            continue
        if unicodedata.east_asian_width(sign) in ("W", "F"):
            width += WIDTH_WIDE_SIGN
        elif "\u0b80" <= sign <= "\u0bff":
            width += WIDTH_TAMIL_LETTER
        elif "\u0400" <= sign <= "\u04ff":
            width += WIDTH_CYRILLIC_LETTER
        else:
            width += 1.0
    return width


def placeholders(text):
    return sorted(set(re.findall(r"\{\d+\}", text)))


def has_single_quote(text):
    return "'" in text.replace("''", "")


def main():
    problems = []
    base = read_properties(BASE_FILE, problems)
    limits = read_limits()

    for key in limits:
        if key not in base:
            problems.append("translation_limits.txt: key is not in the English file: " + key)

    files = [BASE_FILE] + sorted(glob.glob(os.path.join(STRINGS_DIR, "trifa_material_*.properties")))
    for path in files:
        name = os.path.basename(path)
        texts = read_properties(path, problems)
        for key, text in texts.items():
            if key not in base:
                problems.append(name + ": key is not in the English file: " + key)
                continue
            if placeholders(base[key]):
                if placeholders(text) != placeholders(base[key]):
                    problems.append(name + ": " + key + " must have " + " ".join(placeholders(base[key])))
                if has_single_quote(text):
                    problems.append(name + ": " + key + " has a single quote, write two ('')")
            if key in limits and text_width(text) > limits[key]:
                problems.append("%s: %s is too wide: %.1f, allowed %.0f: %s"
                                % (name, key, text_width(text), limits[key], text))
        not_translated = len([key for key in base if key not in texts])
        print("%-36s %3d texts, %3d not translated" % (name, len(texts), not_translated))

    for problem in problems:
        print("PROBLEM " + problem)
    if problems:
        print(str(len(problems)) + " problems")
        return 1
    print("all translations are OK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
