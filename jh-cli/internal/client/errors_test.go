package client

import (
	"strings"
	"testing"
)

func TestExitCodeFor(t *testing.T) {
	cases := []struct {
		code, status, want int
	}{
		{87001, 200, ExitNeedConfirm},
		{87002, 401, ExitUnauthorized},
		{87003, 400, ExitBadArgs},
		{87005, 403, ExitForbidden},
		{87008, 200, ExitNotFound},
		{87006, 429, ExitRateLimited},
		{87020, 200, ExitRateLimited},
		{87021, 200, ExitRateLimited},
		{87022, 429, ExitRateLimited},
		{87023, 403, ExitForbidden},
		{87024, 403, ExitForbidden},
		{87025, 401, ExitUnauthorized},
		{87026, 200, ExitBadArgs},
		{87010, 426, ExitUpgrade},
		{500, 502, ExitUnavailable},
		{503, 200, ExitUnavailable},
		{20010, 200, ExitGeneral},
		{0, 401, ExitUnauthorized},
	}
	for _, c := range cases {
		if got := ExitCodeFor(c.code, c.status); got != c.want {
			t.Errorf("ExitCodeFor(%d,%d)=%d want %d", c.code, c.status, got, c.want)
		}
	}
}

func TestSuggestForCodeIsSpecific(t *testing.T) {
	if got := SuggestForCode(CodeOrgNotBelong, ExitForbidden); got == SuggestFor(ExitForbidden) {
		t.Fatalf("87004 should have its own suggestion, got %q", got)
	}
	if got := SuggestForCode(CodeUserDisabled, ExitForbidden); got == SuggestFor(ExitForbidden) {
		t.Fatalf("87023 should have its own suggestion, got %q", got)
	}
	if got := SuggestForCode(CodeFieldsInvalid, ExitBadArgs); got == SuggestFor(ExitBadArgs) {
		t.Fatalf("87026 should have its own suggestion, got %q", got)
	}
	if got := SuggestForCode(87008, ExitNotFound); got != SuggestFor(ExitNotFound) {
		t.Fatalf("fallback mismatch: %q", got)
	}
}

// 用户不接触命令：建议是写给 Agent 的，凡提到 jiufire 命令都必须说明由 Agent 执行，不得写成让用户执行。
func TestSuggestionsNeverAskUserToRunCommands(t *testing.T) {
	codes := []int{CodeConfirmRequired, CodeTokenInvalid, CodeOrgRequired, CodeOrgNotBelong, CodeNotAuthorized, CodeRateLimited,
		CodeForbidden, CodeNotFound, CodeParamInvalid, CodeVersionTooLow, CodeConfirmTokenInvalid, CodeConfirmParamChanged,
		CodeDictUnknown, CodeDictInvalid, CodeWriteQuotaMin, CodeWriteQuotaDay, CodeServerBusy, CodeUserDisabled,
		CodeOrgUnavailable, CodeTokenRevoked, CodeFieldsInvalid}
	exits := []int{ExitGeneral, ExitBadArgs, ExitUnauthorized, ExitForbidden, ExitNotFound, ExitRateLimited, ExitUnavailable, ExitUpgrade}
	for _, code := range codes {
		for _, exit := range exits {
			s := SuggestForCode(code, exit)
			if strings.Contains(s, "jiufire ") && !strings.Contains(s, "由你") {
				t.Errorf("code=%d exit=%d 的建议提到命令却没说明由 Agent 执行：%s", code, exit, s)
			}
			for _, bad := range []string{"请执行", "请运行", "设置环境变量", "手动下载"} {
				if strings.Contains(s, bad) {
					t.Errorf("code=%d exit=%d 的建议含“%s”：%s", code, exit, bad, s)
				}
			}
		}
	}
}
