#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

REMOTE_URL_DEFAULT="https://github.com/dapao188188/cnapp.git"

usage() {
  cat <<'USAGE'
用法：
  scripts/push_github_https.sh [remote_url]

说明：
  - 默认 remote_url 为 https://github.com/dapao188188/cnapp.git
  - token 不写入仓库；可通过环境变量提供：
      GITHUB_USER=你的用户名
      GITHUB_TOKEN=你的PAT
  - 未提供 GITHUB_TOKEN 时，git 会走正常交互提示输入账号/密码（密码填 PAT）

示例：
  GITHUB_USER=dapao188188 GITHUB_TOKEN=xxxx scripts/push_github_https.sh
USAGE
}

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
  usage
  exit 0
fi

REMOTE_URL="${1:-$REMOTE_URL_DEFAULT}"

if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "ERROR: 当前目录不是 git 仓库：$ROOT_DIR" >&2
  exit 1
fi

# Ensure origin exists
if git remote get-url origin >/dev/null 2>&1; then
  git remote set-url origin "$REMOTE_URL"
else
  git remote add origin "$REMOTE_URL"
fi

echo "origin -> $(git remote get-url origin)"

if [[ -n "${GITHUB_TOKEN:-}" ]]; then
  : "${GITHUB_USER:?已提供 GITHUB_TOKEN 时，也必须提供 GITHUB_USER}"

  # 通过临时 askpass 脚本向 git 提供凭据（避免在脚本里写死 token）
  ASKPASS_DIR="$(mktemp -d)"
  trap 'rm -rf "$ASKPASS_DIR"' EXIT

  cat >"$ASKPASS_DIR/askpass.sh" <<'SH'
#!/usr/bin/env bash
set -euo pipefail
case "$1" in
  *Username*) echo "${GITHUB_USER}" ;;
  *Password*) echo "${GITHUB_TOKEN}" ;;
  *) echo "" ;;
esac
SH
  chmod 700 "$ASKPASS_DIR/askpass.sh"

  export GIT_ASKPASS="$ASKPASS_DIR/askpass.sh"
  export GIT_TERMINAL_PROMPT=0

  echo "使用环境变量凭据推送（不会写入仓库文件）。"
else
  echo "未提供 GITHUB_TOKEN，将进入交互式输入：Username=GitHub用户名，Password=PAT。"
fi

git push -u origin main
git push origin --tags

echo "OK: 已推送 main 与 tags。"


