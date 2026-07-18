#!/usr/bin/env bash
# Run the warp comparison tests via nix-shell (no local Python packages needed).
set -e
cd "$(dirname "$0")"
nix-shell \
  -p python3 python3Packages.opencv4 python3Packages.numpy python3Packages.scipy \
  --run "python3 run_comparison.py"
