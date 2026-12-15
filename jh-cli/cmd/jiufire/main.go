// Command jiufire 是久火 ERP 的 AI Agent 命令行工具。
package main

import (
	"os"

	"jiufire.com/jh-cli/internal/cli"
)

// version 由构建时 -ldflags "-X main.version=x.y.z" 注入。
var version = "0.0.0-dev"

func main() {
	os.Exit(cli.Execute(version))
}
