#!/usr/bin/env bash
# Ký APK phát hành bằng khoá mới, kèm chuỗi chuyển khoá (lineage) do khoá cũ xác nhận.
#
#   Android 13 trở lên : nhận APK theo khoá mới, sau đó từ chối APK chỉ ký bằng khoá cũ.
#   Android 8 tới 12   : vẫn nhận APK theo khoá cũ, vì Google không khuyên xoay khoá ở các bản này.
#
# Cách dùng: scripts/sign_release.sh <apk-chưa-ký> <apk-đã-ký>
# Khoá và mật khẩu chỉ lấy từ biến môi trường (GitHub Secrets), không đọc từ repo, không in ra log.
set -euo pipefail

in_apk="${1:?Thiếu đường dẫn APK chưa ký}"
out_apk="${2:?Thiếu đường dẫn APK đã ký}"

for name in OLD_KEYSTORE_BASE64 OLD_KEYSTORE_PASSWORD NEW_KEYSTORE_BASE64 NEW_KEYSTORE_PASSWORD; do
  if [ -z "${!name:-}" ]; then
    echo "::error::Chưa có secret $name. Thêm ở Settings > Secrets and variables > Actions rồi chạy lại."
    exit 1
  fi
done

if [ -z "${APKSIGNER:-}" ]; then
  tools="$(find "${ANDROID_HOME:?}/build-tools" -mindepth 1 -maxdepth 1 -type d -name '[0-9]*' | grep -v -- '-rc' | sort -V | tail -n 1)"
  APKSIGNER="$tools/apksigner"
fi

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
umask 077
printf '%s' "$OLD_KEYSTORE_BASE64" | base64 -di > "$work/old.ks"
printf '%s' "$NEW_KEYSTORE_BASE64" | base64 -di > "$work/new.ks"

# Mã nhận diện (SHA-256) của chứng chỉ, không phải bí mật.
cert_sha256() { # <tệp khoá> <tên biến chứa mật khẩu>
  local alias
  alias="$(keytool -list -keystore "$1" -storepass:env "$2" 2>/dev/null | awk -F, '/PrivateKeyEntry/ {print $1; exit}')"
  if [ -z "$alias" ]; then
    echo "::error::Không mở được khoá trong secret ứng với $2. Kiểm tra lại mật khẩu và đoạn base64." >&2
    return 1
  fi
  keytool -exportcert -keystore "$1" -storepass:env "$2" -alias "$alias" 2>/dev/null | sha256sum | cut -d' ' -f1
}
old_sha="$(cert_sha256 "$work/old.ks" OLD_KEYSTORE_PASSWORD)"
new_sha="$(cert_sha256 "$work/new.ks" NEW_KEYSTORE_PASSWORD)"
if [ "$old_sha" = "$new_sha" ]; then
  echo "::error::Khoá mới đang trùng khoá cũ. Kiểm tra lại NEW_KEYSTORE_BASE64."
  exit 1
fi

# Khoá cũ chỉ còn một quyền: cho bản mới nhận lại dữ liệu của bản đã cài.
"$APKSIGNER" rotate --out "$work/lineage" \
  --old-signer --ks "$work/old.ks" --ks-pass env:OLD_KEYSTORE_PASSWORD \
    --set-installed-data true --set-rollback false \
    --set-shared-uid false --set-permission false --set-auth false \
  --new-signer --ks "$work/new.ks" --ks-pass env:NEW_KEYSTORE_PASSWORD

mkdir -p "$(dirname "$out_apk")"
"$APKSIGNER" sign \
  --ks "$work/old.ks" --ks-pass env:OLD_KEYSTORE_PASSWORD \
  --next-signer --ks "$work/new.ks" --ks-pass env:NEW_KEYSTORE_PASSWORD \
  --lineage "$work/lineage" --rotation-min-sdk-version 33 \
  --out "$out_apk" "$in_apk"

# Tự kiểm tra trước khi cho tải lên.
on_new="$("$APKSIGNER" verify --min-sdk-version 33 --print-certs "$out_apk")"
on_old="$("$APKSIGNER" verify --min-sdk-version 26 --max-sdk-version 32 --print-certs "$out_apk")"
if ! grep -qi "$new_sha" <<< "$on_new"; then
  echo "::error::APK chưa mang khoá mới trên Android 13 trở lên."
  exit 1
fi
if ! grep -qi "$old_sha" <<< "$on_old"; then
  echo "::error::APK sẽ không cài đè được trên Android 12 trở xuống."
  exit 1
fi

pretty="$(printf '%s' "$new_sha" | tr 'a-f' 'A-F' | sed 's/../&:/g; s/:$//')"
echo "Đã ký bằng khoá mới. SHA-256 của khoá mới: $pretty"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  printf '### Khoá ký APK\n\nĐã ký bằng khoá mới, kèm chuỗi chuyển khoá từ khoá cũ.\n\nSHA-256 của khoá mới: `%s`\n' "$pretty" >> "$GITHUB_STEP_SUMMARY"
fi
