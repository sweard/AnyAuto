#!/usr/bin/env bash
# Recreate one historical test build in a new directory, outside the working tree.
set -euo pipefail
lab=$(cd "$(dirname "$0")" && pwd)
if [[ $# != 2 ]]; then
    echo "Usage: bash restore.sh <variant> <new directory>" >&2
    exit 2
fi
variant=$1
dest=$2
case "$variant" in
    pan-debug|debug|zoom-debug|repeat-debug|back-debug)
        base=3a2fa977e7d21d9a78ac71204194768dd925ddff
        patches=("$lab/../rotary-dhu/debug.patch")
        if [[ $variant == back-debug ]]; then
            patches+=("$lab/patches/repeat-debug.patch")
        fi
        if [[ $variant != pan-debug ]]; then
            patches+=("$lab/patches/$variant.patch")
        fi
        ;;
    dynamic-debug|rail-debug|cpu-debug|wake-debug|rotate-wake-debug)
        base=5a17e292870e6e4f8df8ea37bbe9e49c06455bca
        patches=("$lab/../dynamic-pan/debug.patch")
        if [[ $variant != dynamic-debug ]]; then
            patches+=("$lab/patches/rail-debug.patch")
        fi
        case "$variant" in
            cpu-debug) patches+=("$lab/patches/cpu-debug.patch") ;;
            wake-debug|rotate-wake-debug) patches+=("$lab/patches/wake-debug.patch") ;;
        esac
        if [[ $variant == rotate-wake-debug ]]; then
            patches+=("$lab/patches/rotate-wake-debug.patch")
        fi
        ;;
    *) echo "Unknown variant: $variant" >&2; exit 2 ;;
esac

mkdir -- "$dest"
git -C "$lab/../.." archive "$base" AndroidManifest.xml build.sh LICENSE src res tools | tar -x -C "$dest"
for patch in "${patches[@]}"; do
    git -C "$dest" apply --whitespace=nowarn "$patch"
done
