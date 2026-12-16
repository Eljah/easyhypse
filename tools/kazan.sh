#!/usr/bin/env bash
# Regenerate from a local Sentinel-2 TCI.tif or use GDAL range reads.
# Contains modified Copernicus Sentinel data 2024.
set -eu
cd "$(dirname "$0")/.."
src=${1:-/vsicurl/https://sentinel-cogs.s3.us-west-2.amazonaws.com/sentinel-s2-l2a-cogs/39/U/UB/2024/7/S2A_39UUB_20240707_0_L2A/TCI.tif}
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
gdalwarp -ovr NONE -t_srs "+proj=aeqd +lat_0=55.775824 +lon_0=48.96963 +datum=WGS84 +units=m" \
  -te -10000 -15820 20720 14900 -ts 2048 2048 -r average "$src" "$temp/kazan.tif"
gdal_translate --config GDAL_PAM_ENABLED NO -of JPEG -co QUALITY=90 "$temp/kazan.tif" assets/kazan.jpg
