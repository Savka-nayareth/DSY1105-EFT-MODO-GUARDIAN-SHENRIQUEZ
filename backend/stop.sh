#!/usr/bin/env bash

BASE="$(cd "$(dirname "$0")" && pwd)"

for file in "$BASE"/runtime/*.pid; do
    [ -f "$file" ] || continue
    pid="$(cat "$file")"
    args="$(ps -p "$pid" -o args= 2>/dev/null || true)"

    if [[ "$args" == *"$BASE"* ]]; then
        kill "$pid" 2>/dev/null || true
    fi

    rm -f "$file"
done

echo "Servicios Modo Guardian detenidos."
