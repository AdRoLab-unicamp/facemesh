#!/bin/sh
set -eu

ROOT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
PARTS_DIR="$ROOT_DIR/mediapipe-jni-parts"
OUTPUT="$ROOT_DIR/app/src/main/jniLibs/libmediapipe_jni.so"
TEMP_OUTPUT="$OUTPUT.tmp"
EXPECTED_SHA256=0337f5646e758a715e98eaafa9efed4113fc94cb38a879d80c4aa2b87becc807

mkdir -p "$(dirname "$OUTPUT")"
cat "$PARTS_DIR/part-001.bin" \
    "$PARTS_DIR/part-002.bin" \
    "$PARTS_DIR/part-003.bin" \
    "$PARTS_DIR/part-004.bin" \
    "$PARTS_DIR/part-005.bin" > "$TEMP_OUTPUT"

if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL_SHA256=$(sha256sum "$TEMP_OUTPUT" | awk '{print $1}')
elif command -v shasum >/dev/null 2>&1; then
    ACTUAL_SHA256=$(shasum -a 256 "$TEMP_OUTPUT" | awk '{print $1}')
else
    rm -f "$TEMP_OUTPUT"
    echo "Error: sha256sum or shasum is required to verify the reconstructed file." >&2
    exit 1
fi

if [ "$ACTUAL_SHA256" != "$EXPECTED_SHA256" ]; then
    rm -f "$TEMP_OUTPUT"
    echo "Error: reconstructed file checksum does not match." >&2
    exit 1
fi

mv "$TEMP_OUTPUT" "$OUTPUT"
echo "Reconstructed and verified: $OUTPUT"
