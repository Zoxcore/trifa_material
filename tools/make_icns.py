#!/usr/bin/env python3
#
# Makes a macOS icon file (.icns) from PNG pictures. It needs only Python 3.
#
#   usage: tools/make_icns.py <output .icns> <directory with the PNG files>
#
# The directory must hold square PNG files named by their size in pixels:
#   32.png 64.png 128.png 256.png 512.png 1024.png
#
# An .icns file is simple: the 4 letters "icns", the size of the whole
# file, and then one block per picture. A block is a 4 letter type, the
# size of the block and the PNG file as it is.

import os
import struct
import sys

# the block types that hold a PNG picture, and the size of that picture
# (the "@2x" types are the pictures for high resolution screens)
ICON_TYPES = [
    ("ic07", 128),   # 128x128
    ("ic08", 256),   # 256x256
    ("ic09", 512),   # 512x512
    ("ic10", 1024),  # 512x512@2x
    ("ic11", 32),    # 16x16@2x
    ("ic12", 64),    # 32x32@2x
    ("ic13", 256),   # 128x128@2x
    ("ic14", 512),   # 256x256@2x
]

PNG_FILE_START = b"\x89PNG\r\n\x1a\n"


def main():
    if len(sys.argv) != 3:
        print("usage: make_icns.py <output .icns> <directory with the PNG files>")
        return 1
    output_file = sys.argv[1]
    png_directory = sys.argv[2]

    blocks = b""
    for icon_type, size in ICON_TYPES:
        png_file = os.path.join(png_directory, str(size) + ".png")
        if not os.path.isfile(png_file):
            print("file not found: " + png_file)
            return 1
        with open(png_file, "rb") as f:
            png_data = f.read()
        if not png_data.startswith(PNG_FILE_START):
            print("not a PNG file: " + png_file)
            return 1
        # a block: type (4 bytes), size of the block with its 8 byte head, data
        blocks += icon_type.encode("ascii") + struct.pack(">I", len(png_data) + 8) + png_data

    # the file: "icns", size of the whole file with its 8 byte head, blocks
    with open(output_file, "wb") as f:
        f.write(b"icns" + struct.pack(">I", len(blocks) + 8) + blocks)
    print("icns file written to: " + output_file)
    return 0


if __name__ == "__main__":
    sys.exit(main())
