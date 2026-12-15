package client

import (
	"context"
	"net/http"
	"net/http/httptest"
	"sync/atomic"
	"testing"

	"jiufire.com/jh-cli/internal/config"
)

func newTestClient(t *testing.T, url string) *Client {
	t.Helper()
	c, err := New(&config.Resolved{BaseURL: url, APIToken: "jf_test", OrgID: "1"}, "0.0.0-test", false, "")
	if err != nil {
		t.Fatalf("New: %v", err)
	}
	return c
}

func TestRateLimitedReadIsNotRetried(t *testing.T) {
	var hits int32
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		atomic.AddInt32(&hits, 1)
		w.Header().Set("Retry-After", "7")
		w.WriteHeader(http.StatusTooManyRequests)
		_, _ = w.Write([]byte(`{"success":false,"code":87006,"msg":"请求过于频繁，请稍后再试"}`))
	}))
	defer srv.Close()

	res, err := newTestClient(t, srv.URL).Post(context.Background(), "crm/customer/page", nil, false)
	if err != nil {
		t.Fatalf("Post: %v", err)
	}
	if got := atomic.LoadInt32(&hits); got != 1 {
		t.Fatalf("429 被重试了：请求 %d 次，期望 1 次", got)
	}
	if res.RetryAfter != 7 || res.Code != CodeRateLimited || ExitCodeFor(res.Code, res.HTTPStatus) != ExitRateLimited {
		t.Fatalf("unexpected result: retryAfter=%d code=%d status=%d", res.RetryAfter, res.Code, res.HTTPStatus)
	}
}

func TestUnavailableReadIsStillRetried(t *testing.T) {
	var hits int32
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if atomic.AddInt32(&hits, 1) == 1 {
			w.WriteHeader(http.StatusServiceUnavailable)
			return
		}
		_, _ = w.Write([]byte(`{"success":true,"code":200,"data":{}}`))
	}))
	defer srv.Close()

	res, err := newTestClient(t, srv.URL).Post(context.Background(), "meta/whoami", nil, false)
	if err != nil {
		t.Fatalf("Post: %v", err)
	}
	if !res.Success || atomic.LoadInt32(&hits) != 2 {
		t.Fatalf("503 后应重试一次并成功：success=%v hits=%d", res.Success, hits)
	}
}

func TestAgentNameOnlySupported(t *testing.T) {
	t.Setenv("CLAUDECODE", "")
	t.Setenv("CLAUDE_CODE_ENTRYPOINT", "")
	t.Setenv("CODEX_SANDBOX", "")
	t.Setenv("CODEX_HOME", "")
	t.Setenv("WORKBUDDY", "")
	cases := map[string]string{"workbuddy": "WorkBuddy", "accio-work": "AccioWork", "qwen": "千问", "邮件工作助理": "Other", "": "Other"}
	for in, want := range cases {
		if got := AgentName(in); got != want {
			t.Fatalf("AgentName(%q) = %q, want %q", in, got, want)
		}
	}
}

func TestHeaderValueEncodesNonASCII(t *testing.T) {
	if got := headerValue("Claude Code"); got != "Claude Code" {
		t.Fatalf("ASCII 值不应编码：%q", got)
	}
	if got := headerValue("千问"); got != "%E5%8D%83%E9%97%AE" {
		t.Fatalf("中文应做 UTF-8 百分号编码：%q", got)
	}
}
