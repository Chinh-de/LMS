#!/usr/bin/env bash
# Đếm số dòng THÊM vào mã sản phẩm so với nhánh gốc. Vượt giới hạn thì thoát mã 1.
# Dùng: scripts/pr-size.sh [base-ref]   (mặc định origin/main; CI truyền origin/<base của PR>)
# Không tính: test, tài liệu (.md), lockfile, file sinh, ảnh, file bị xóa.
set -euo pipefail

BASE="${1:-origin/main}"
LIMIT="${PR_SIZE_LIMIT:-400}"

is_counted() {
  case "$1" in
    *.md|*.svg|*.png|*.jpg|*.lock|*/pnpm-lock.yaml|*/package-lock.json) return 1 ;;
    */dist/*|*/target/*|*/node_modules/*) return 1 ;;
    backend/src/test/*|web/e2e/*|*.test.ts|*.test.tsx|*.spec.ts) return 1 ;;
    docs/*|design-system/*) return 1 ;;
  esac
  return 0
}

total=0
report=""
while IFS=$'\t' read -r added _deleted path; do
  [ "$added" = "-" ] && continue          # file nhị phân
  is_counted "$path" || continue
  [ "$added" -eq 0 ] && continue
  total=$((total + added))
  report+="$(printf '%6d  %s' "$added" "$path")"$'\n'
done < <(git diff --numstat "$BASE"...HEAD)

printf '%s' "$report" | sort -rn | head -20
echo "Tổng dòng thêm trong mã sản phẩm: $total (giới hạn $LIMIT)"

if [ "$total" -gt "$LIMIT" ]; then
  echo "PR quá lớn. Tách thành PR nối tiếp (domain -> persistence -> REST -> web), xem AGENTS.md." >&2
  echo "Nếu thật sự không tách được: thêm nhãn size-exception và ghi lý do trong PR." >&2
  exit 1
fi
