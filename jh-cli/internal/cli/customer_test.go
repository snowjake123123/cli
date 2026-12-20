package cli

import (
	"strings"
	"testing"

	"jiufire.com/jh-cli/internal/client"
)

func TestPoolKeywordProblem(t *testing.T) {
	bad := []string{"", "   ", "麦", " 麦 ", "\t"}
	for _, keyword := range bad {
		if got := poolKeywordProblem(keyword); got == "" {
			t.Errorf("keyword %q 应被拒绝", keyword)
		}
	}
	good := []string{"麦德", "麦德龙", " 麦德龙 ", "ACME"}
	for _, keyword := range good {
		if got := poolKeywordProblem(keyword); got != "" {
			t.Errorf("keyword %q 不应被拒绝，got %q", keyword, got)
		}
	}
}

// 提示文案不拼接关键词原文，避免把用户输入的敏感值带进错误信息。
func TestPoolKeywordProblemDoesNotEchoKeyword(t *testing.T) {
	msg := poolKeywordProblem("张")
	if !strings.Contains(msg, "2 个字符") {
		t.Errorf("提示应说明至少 2 个字符：%q", msg)
	}
	if strings.Contains(msg, "张") {
		t.Errorf("提示不应包含关键词原文：%q", msg)
	}
}

// 87032（公海仅公开信息）按权限受限处理，并给出“走私海或先认领”的建议。
func TestPoolPublicOnlyErrorMapping(t *testing.T) {
	if got := client.ExitCodeFor(client.CodePoolPublicOnly, 200); got != client.ExitForbidden {
		t.Errorf("87032 exit=%d want %d", got, client.ExitForbidden)
	}
	suggest := client.SuggestForCode(client.CodePoolPublicOnly, client.ExitForbidden)
	if !strings.Contains(suggest, "公海") || !strings.Contains(suggest, "认领") {
		t.Errorf("建议应说明公海限制与认领：%q", suggest)
	}
}
