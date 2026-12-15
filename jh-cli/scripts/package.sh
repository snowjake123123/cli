#!/bin/sh
# 打包 OSS 发布目录：按 .goreleaser.yaml 的命名交叉编译 5 个平台，生成可原样上传到 OSS Bucket 根的目录。
#
# 用法：scripts/package.sh <版本号> [输出目录，默认 dist/oss]
#   scripts/package.sh 0.2.3
#
# 产物（上传时保持目录结构）：
#   <输出目录>/apps/agent-cli/install.sh、install.ps1
#   <输出目录>/apps/agent-cli/releases/latest.txt          内容为本次版本号
#   <输出目录>/apps/agent-cli/releases/<版本>/jiufire_<版本>_<系统>_<架构>.tar.gz|zip、checksums.txt
#
# 依赖：go、tar、zip，以及 shasum 或 sha256sum。
set -eu

VERSION="${1:-}"
OUT="${2:-dist/oss}"
case "$VERSION" in
  [0-9]*.[0-9]*.[0-9]*) ;;
  *) echo "用法：scripts/package.sh <版本号，如 0.2.3> [输出目录]" >&2; exit 2 ;;
esac

ROOT=$(cd "$(dirname "$0")/.." && pwd)
cd "$ROOT"
if [ -n "$(git status --porcelain 2>/dev/null)" ]; then
  echo "警告：工作区有未提交改动，安装包将包含这些改动" >&2
fi

case "$OUT" in /*) ;; *) OUT="$ROOT/$OUT" ;; esac
BASE="$OUT/apps/agent-cli"
REL="$BASE/releases/$VERSION"
if [ -e "$REL" ]; then
  echo "$REL 已存在：已发布的版本不要覆盖（安装与升级会校验 checksums），请换新版本号或先删除该目录" >&2
  exit 1
fi
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$REL"

for target in darwin/amd64 darwin/arm64 linux/amd64 linux/arm64 windows/amd64; do
  os=${target%/*}
  arch=${target#*/}
  bin=jiufire
  [ "$os" = windows ] && bin=jiufire.exe
  dir="$WORK/${os}_${arch}"
  mkdir -p "$dir"
  echo "构建 $os/$arch"
  CGO_ENABLED=0 GOOS=$os GOARCH=$arch go build -trimpath -ldflags "-s -w -X main.version=$VERSION" \
    -o "$dir/$bin" ./cmd/jiufire
  cp README.md "$dir/"
  name="jiufire_${VERSION}_${os}_${arch}"
  if [ "$os" = windows ]; then
    (cd "$dir" && zip -q -X "$REL/$name.zip" "$bin" README.md)
  else
    (cd "$dir" && COPYFILE_DISABLE=1 tar -czf "$REL/$name.tar.gz" "$bin" README.md)
  fi
done

if command -v sha256sum >/dev/null 2>&1; then
  (cd "$REL" && sha256sum jiufire_"$VERSION"_* > checksums.txt)
else
  (cd "$REL" && shasum -a 256 jiufire_"$VERSION"_* > checksums.txt)
fi
cp scripts/install.sh scripts/install.ps1 "$BASE/"
printf '%s\n' "$VERSION" > "$BASE/releases/latest.txt"

echo
echo "完成：$OUT"
echo "上传：把 $OUT/apps 整个目录上传到 OSS Bucket 根（对象公共读），先传 releases/$VERSION/，最后再覆盖 releases/latest.txt。"
echo "install.sh、install.ps1、latest.txt 的 Content-Type 设为 text/plain; charset=utf-8；开了 CDN 时刷新 apps/agent-cli/ 缓存。"
