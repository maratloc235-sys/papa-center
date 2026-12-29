#!/usr/bin/env bash
# Termux: pkg install -y git gh && gh auth login && bash publish.sh /путь/к/папке/с/ключом
set -euo pipefail
cd "$(dirname "$0")"
keys="${1:?Укажите папку с файлами keystore.b64 и keystore.password}"
test -f "$keys/keystore.b64" && test -f "$keys/keystore.password"

[ -d .git ] || git init -b main
git config user.name >/dev/null || git config user.name "$(gh api user -q .login)"
git config user.email >/dev/null || git config user.email "$(gh api user -q .login)@users.noreply.github.com"
git add -A
git diff --cached --quiet || git commit -m "Папин центр"
git remote get-url origin >/dev/null 2>&1 || gh repo create papa-center --private --source . --remote origin
gh auth setup-git

repo="$(gh repo view --json nameWithOwner -q .nameWithOwner)"
gh secret set KEYSTORE_BASE64 -R "$repo" < "$keys/keystore.b64"
gh secret set KEYSTORE_PASSWORD -R "$repo" < "$keys/keystore.password"
git push -u origin main
echo "Сборка запущена: https://github.com/$repo/actions"
