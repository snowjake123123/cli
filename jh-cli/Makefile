VERSION ?= $(shell git describe --tags --always --dirty 2>/dev/null || echo 0.0.0-dev)

.PHONY: build test vet fmt snapshot package

build:
	CGO_ENABLED=0 go build -trimpath -ldflags "-s -w -X main.version=$(VERSION)" -o bin/jiufire ./cmd/jiufire

test:
	go test ./...

vet:
	go vet ./...

fmt:
	gofmt -w cmd internal

snapshot:
	goreleaser release --snapshot --clean

# 生成 OSS 发布目录：make package VERSION=0.2.3（输出到 dist/oss，见 scripts/package.sh）
package:
	scripts/package.sh $(VERSION)
