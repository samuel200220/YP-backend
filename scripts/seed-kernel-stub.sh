#!/usr/bin/env bash
set -euo pipefail

backend_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
stub_env_file="$backend_dir/.env.stub.local"
backend_env_file="$backend_dir/.env.local"

read_env_value() {
    local file value
    for file in "$stub_env_file" "$backend_env_file"; do
        [[ -f "$file" ]] || continue
        value="$(awk -F= -v key="$1" '$1 == key { sub(/^[^=]*=/, ""); print; exit }' "$file")"
        if [[ -n "$value" ]]; then
            printf '%s' "$value"
            return 0
        fi
    done
}

port="${KERNEL_STUB_PORT:-$(read_env_value KERNEL_STUB_PORT)}"
port="${port:-8080}"
base_url="${KERNEL_STUB_URL:-http://localhost:$port}"
admin_token="${KERNEL_STUB_ADMIN_TOKEN:-$(read_env_value KERNEL_STUB_ADMIN_TOKEN)}"
admin_token="${admin_token:-local-only-kernel-stub-admin}"

curl --fail --silent --show-error \
    --retry 10 --retry-connrefused --retry-delay 1 --max-time 60 \
    --request POST "$base_url/__admin/seed" \
    --header "Authorization: Bearer $admin_token" \
    --header "Content-Type: application/json" \
    --data '{}'
printf '\n'
