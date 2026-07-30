#!/usr/bin/env bash
# Fetches the exact Litematica + MaLiLib jars this mod builds against, into libs/.
# These versions are not on a public Maven repo, so we pull them from Modrinth's CDN.
# Target: Minecraft 1.21.11 / Fabric.
set -euo pipefail

cd "$(dirname "$0")"
mkdir -p libs

# MaLiLib 1.21.11-0.27.16
MALILIB_URL="https://cdn.modrinth.com/data/GcWjdA9I/versions/oaU4Ys3J/malilib-fabric-1.21.11-0.27.16.jar"
# Litematica 1.21.11-0.26.12
LITEMATICA_URL="https://cdn.modrinth.com/data/bEpr0Arc/versions/b3dJnV8d/litematica-fabric-1.21.11-0.26.12.jar"

echo "Downloading MaLiLib ..."
curl -fSL --retry 3 -o libs/malilib.jar "$MALILIB_URL"
echo "Downloading Litematica ..."
curl -fSL --retry 3 -o libs/litematica.jar "$LITEMATICA_URL"

echo "Done. libs/ now contains:"
ls -l libs/*.jar
