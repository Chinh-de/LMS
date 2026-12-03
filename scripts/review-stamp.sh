#!/usr/bin/env bash
# Dấu "đã qua /lms-review" cho một commit. Lưu trong .git nên không bao giờ bị commit.
# Dùng: scripts/review-stamp.sh write [sha]   ghi dấu (mặc định HEAD); chỉ /lms-review gọi
#       scripts/review-stamp.sh check [sha]   thoát 0 nếu có dấu, 1 nếu không
set -euo pipefail

cmd="${1:-check}"
sha="$(git rev-parse "${2:-HEAD}")"
dir="$(git rev-parse --git-common-dir)/lms-review"

case "$cmd" in
  write)
    mkdir -p "$dir"
    date -u +%Y-%m-%dT%H:%M:%SZ > "$dir/$sha"
    echo "Đã ghi dấu review cho $sha"
    ;;
  check)
    if [ -f "$dir/$sha" ]; then
      exit 0
    fi
    echo "Commit $sha chưa qua /lms-review." >&2
    exit 1
    ;;
  *)
    echo "Dùng: $0 write|check [sha]" >&2
    exit 2
    ;;
esac
