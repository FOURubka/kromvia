#!/bin/sh
set -e
cd "$(dirname "$0")/.."
mkdir -p public
cp -r ../public/bee ../public/models ../public/logo.svg public/
cp art/bee/*.webp public/bee/
cp ../design/logo-mark.svg public/logo-mark.svg
mkdir -p launcher/art launcher/profile
cp ../src/art/capes.ts ../src/art/procedural.ts ../src/art/cosmetics.json ../src/art/voxels.json ../src/art/sets.json ../src/art/wear.ts ../src/art/gltf.ts ../src/art/catalog.ts ../src/art/worn.ts ../src/art/devCape.ts ../src/art/devMark.ts launcher/art/
cp ../src/profile/card.ts ../src/profile/badges.ts launcher/profile/
cp ../src/art/emblems.ts launcher/art/
node scripts/modules.mjs
node scripts/badges.mjs
