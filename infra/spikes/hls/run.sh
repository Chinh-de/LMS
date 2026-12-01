#!/usr/bin/env bash
# Thử nghiệm: FFmpeg -> HLS -> Nginx secure_link. Chạy: bash run.sh (cần ffmpeg, docker, openssl, curl)
set -euo pipefail
cd "$(dirname "$0")"

export HLS_SECRET="$(openssl rand -hex 16)"
ASSET="demo-asset"
DIR="out/media/$ASSET"
rm -rf out && mkdir -p "$DIR"

echo "== Tạo clip thử 60 giây 1080p"
ffmpeg -loglevel error -f lavfi -i testsrc2=size=1920x1080:rate=30 -f lavfi -i sine=frequency=440 \
  -t 60 -c:v libx264 -preset veryfast -pix_fmt yuv420p -c:a aac out/input.mp4

transcode() { # $1 = số luồng (0 = tự động)
  local start end
  start=$(date +%s%N)
  ffmpeg -y -loglevel error -i out/input.mp4 -c:v libx264 -preset veryfast -threads "$1" \
    -vf "scale=-2:720" -g 180 -keyint_min 180 -sc_threshold 0 -c:a aac \
    -hls_time 6 -hls_playlist_type vod -hls_segment_filename "$DIR/seg_%03d.ts" "$DIR/index.m3u8"
  end=$(date +%s%N)
  echo "chuyển 60 giây sang 720p, threads=$1: $(( (end - start) / 1000000 )) ms"
}
transcode 0
transcode 2

sign() { # $1 = expires, $2 = asset
  printf '%s' "$1/$2 $HLS_SECRET" | openssl md5 -binary | openssl base64 | tr '+/' '-_' | tr -d '='
}

docker compose up -d --quiet-pull
trap 'docker compose down >/dev/null 2>&1' EXIT

BASE="http://localhost:8088/hls"
NOW=$(date +%s)
FUTURE=$((NOW + 300))
PAST=$((NOW - 10))
GOOD="$BASE/$(sign $FUTURE $ASSET)/$FUTURE/$ASSET"
curl -s -o /dev/null --retry 30 --retry-delay 1 --retry-all-errors http://localhost:8088/

failures=0
check() { # $1 = mô tả, $2 = mã mong đợi, $3 = url
  local code
  code=$(curl -s -o /dev/null -w '%{http_code}' "$3")
  if [ "$code" = "$2" ]; then echo "PASS $1 ($code)"; else echo "FAIL $1: mong $2, nhận $code"; failures=1; fi
}

FIRST_SEGMENT=$(curl -s "$GOOD/index.m3u8" | grep -m1 '\.ts' | tr -d '\r')
check "playlist với link đúng" 200 "$GOOD/index.m3u8"
check "segment tương đối với link đúng" 200 "$GOOD/$FIRST_SEGMENT"
check "token sai" 403 "$BASE/AAAAAAAAAAAAAAAAAAAAAA/$FUTURE/$ASSET/index.m3u8"
check "link hết hạn" 410 "$BASE/$(sign $PAST $ASSET)/$PAST/$ASSET/index.m3u8"
check "đổi assetId" 403 "$BASE/$(sign $FUTURE $ASSET)/$FUTURE/other-asset/index.m3u8"
check "kéo dài thời hạn" 403 "$BASE/$(sign $FUTURE $ASSET)/$((FUTURE + 999))/$ASSET/index.m3u8"
check "không có token" 404 "http://localhost:8088/media/$ASSET/index.m3u8"
exit $failures
