#!/bin/sh
# 久火 CLI 安装脚本：下载对应平台产物，校验 SHA-256，安装到 /usr/local/bin 或 ~/.local/bin。
# 环境变量：
#   JIUFIRE_CLI_VERSION  指定版本（默认读取 latest.txt）
#   JIUFIRE_CLI_MIRROR   下载地址根（默认 https://erp.jiufire.com/agent-cli/releases）
set -eu

MIRROR="${JIUFIRE_CLI_MIRROR:-https://erp.jiufire.com/agent-cli/releases}"

fail() {
  echo "安装失败：$1" >&2
  exit 1
}

need() {
  command -v "$1" >/dev/null 2>&1 || fail "缺少命令 $1"
}

need curl
need tar
if command -v sha256sum >/dev/null 2>&1; then
  SHA="sha256sum"
elif command -v shasum >/dev/null 2>&1; then
  SHA="shasum -a 256"
else
  fail "缺少 sha256sum 或 shasum"
fi

case "$(uname -s)" in
  Darwin) OS=darwin ;;
  Linux) OS=linux ;;
  *) fail "暂不支持的系统 $(uname -s)，Windows 请在 PowerShell 中使用 install.ps1" ;;
esac
case "$(uname -m)" in
  x86_64|amd64) ARCH=amd64 ;;
  arm64|aarch64) ARCH=arm64 ;;
  *) fail "暂不支持的架构 $(uname -m)" ;;
esac

VERSION="${JIUFIRE_CLI_VERSION:-}"
if [ -z "$VERSION" ]; then
  VERSION="$(curl -fsSL "$MIRROR/latest.txt" | tr -d ' \r\n')" || fail "无法获取最新版本"
fi
VERSION="${VERSION#v}"
ARCHIVE="jiufire_${VERSION}_${OS}_${ARCH}.tar.gz"

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
echo "下载 jiufire $VERSION ($OS/$ARCH)…" >&2
curl -fsSL "$MIRROR/$VERSION/$ARCHIVE" -o "$TMP/$ARCHIVE" || fail "下载 $ARCHIVE 失败"
curl -fsSL "$MIRROR/$VERSION/checksums.txt" -o "$TMP/checksums.txt" || fail "下载校验文件失败"
EXPECTED="$(grep " $ARCHIVE\$" "$TMP/checksums.txt" | awk '{print $1}')"
[ -n "$EXPECTED" ] || fail "校验文件中没有 $ARCHIVE"
ACTUAL="$(cd "$TMP" && $SHA "$ARCHIVE" | awk '{print $1}')"
[ "$EXPECTED" = "$ACTUAL" ] || fail "SHA-256 校验不一致"
tar -xzf "$TMP/$ARCHIVE" -C "$TMP" jiufire || fail "解压失败"

if [ -w /usr/local/bin ]; then
  DEST=/usr/local/bin
else
  DEST="$HOME/.local/bin"
  mkdir -p "$DEST"
fi
install -m 0755 "$TMP/jiufire" "$DEST/jiufire"
echo "已安装到 $DEST/jiufire" >&2
case ":$PATH:" in
  *":$DEST:"*) ;;
  *) echo "请把 $DEST 加入 PATH，例如：echo 'export PATH=\"$DEST:\$PATH\"' >> ~/.zshrc" >&2 ;;
esac
echo "下一步：在久火 ERP 右上角头像菜单「我的令牌」生成令牌（每个组织各生成一个），然后运行 jiufire doctor" >&2
