// Package client 封装对久火网关 /api/agent/** 的 HTTP 调用。
package client

import (
	"bytes"
	"context"
	"crypto/rand"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"os"
	"os/user"
	"runtime"
	"strconv"
	"strings"
	"time"

	"jiufire.com/jh-cli/internal/config"
)

// 请求头。
const (
	HeaderAPIKey       = "X-API-Key"
	HeaderOrgID        = "X-Jiufire-Org-Id"
	HeaderOrgName      = "X-Jiufire-Org-Name"
	HeaderUserPrompt   = "X-Agent-User-Prompt"
	HeaderAgentName    = "X-Agent-Name"
	HeaderClientID     = "X-Agent-Client-Id"
	HeaderCLIVersion   = "X-Agent-CLI-Version"
	HeaderConfirmToken = "X-Agent-Confirm-Token"
	HeaderTraceID      = "X-Trace-Id"
)

// 读请求最多重试次数（网络错误与 502/503/504）。
const maxReadRetries = 2

// Client 是 Agent 接口客户端。
type Client struct {
	cfg          *config.Resolved
	httpClient   *http.Client
	version      string
	verbose      bool
	confirmToken string
	userPrompt   string
}

// UserPromptMaxRunes 是用户原始指令最多保留的字数（请求头长度受网关限制，与服务端一致）。
const UserPromptMaxRunes = 300

// WithUserPrompt 设置本条命令的用户原始指令（写入操作记录）；超长截断。
func (c *Client) WithUserPrompt(prompt string) *Client {
	c.userPrompt = TruncatePrompt(prompt)
	return c
}

// TruncatePrompt 去掉首尾空白并按字数截断。
func TruncatePrompt(prompt string) string {
	r := []rune(strings.TrimSpace(prompt))
	if len(r) > UserPromptMaxRunes {
		r = r[:UserPromptMaxRunes]
	}
	return string(r)
}

// Result 是服务端 BaseResult 及链路信息。
type Result struct {
	HTTPStatus int
	Success    bool            `json:"success"`
	Code       int             `json:"code"`
	Msg        string          `json:"msg"`
	Data       json.RawMessage `json:"data"`
	TraceID    string
	// RetryAfter 是服务端限流时建议等待的秒数（Retry-After），0 表示未提供。
	RetryAfter int
	// OrgID、OrgName 是服务端回传的本次请求生效组织（旧版服务端不回传）。
	OrgID   string
	OrgName string
}

// New 创建客户端；会校验必需配置与 HTTPS（组织由调用方按接口决定是否携带）。
func New(cfg *config.Resolved, version string, verbose bool, confirmToken string) (*Client, error) {
	if cfg.BaseURL == "" {
		return nil, &CLIError{Exit: ExitBadArgs, Code: "CONFIG_MISSING", Message: "未配置久火地址",
			Suggest: "请用户在久火网页右上角头像菜单「我的令牌」点「安装到 Agent」复制安装提示发给你（或直接告诉你久火网址），由你执行 jiufire config set base_url <地址>"}
	}
	if cfg.APIToken == "" {
		return nil, &CLIError{Exit: ExitUnauthorized, Code: "CONFIG_MISSING", Message: "未配置 API 令牌",
			Suggest: "请用户在久火网页切换到要用的组织，点右上角头像菜单「我的令牌」生成令牌并把「安装到 Agent」的提示发给你，由你执行 jiufire config add-token <令牌>"}
	}
	u, err := url.Parse(cfg.BaseURL)
	if err != nil || u.Host == "" {
		return nil, &CLIError{Exit: ExitBadArgs, Code: "CONFIG_INVALID", Message: "久火地址格式错误：" + cfg.BaseURL}
	}
	if u.Scheme != "https" && !cfg.Insecure && !isLocalHost(u.Hostname()) {
		return nil, &CLIError{Exit: ExitBadArgs, Code: "INSECURE_URL", Message: "只允许 HTTPS 地址：" + cfg.BaseURL,
			Suggest: "久火地址应以 https:// 开头，向用户确认正确网址后由你重新写入；JIUFIRE_INSECURE=1 只用于开发人员本地调试"}
	}
	return &Client{
		cfg:          cfg,
		httpClient:   &http.Client{Timeout: 60 * time.Second},
		version:      version,
		verbose:      verbose,
		confirmToken: confirmToken,
	}, nil
}

// Post 调用 /api/agent/{path}；write=true 时不自动重试。
func (c *Client) Post(ctx context.Context, path string, body any, write bool) (*Result, error) {
	payload := []byte("{}")
	if body != nil {
		var err error
		if payload, err = json.Marshal(body); err != nil {
			return nil, err
		}
	}
	endpoint := c.cfg.BaseURL + "/api/agent/" + strings.TrimLeft(path, "/")
	traceID := newTraceID()
	var lastErr error
	attempts := 1
	if !write {
		attempts += maxReadRetries
	}
	for i := 0; i < attempts; i++ {
		if i > 0 {
			time.Sleep(time.Duration(i) * 500 * time.Millisecond)
		}
		result, retryable, err := c.do(ctx, endpoint, payload, traceID)
		if err == nil && !retryable {
			return result, nil
		}
		if err == nil && retryable && i == attempts-1 {
			return result, nil
		}
		if err != nil {
			lastErr = err
		}
	}
	return nil, &CLIError{Exit: ExitUnavailable, Code: "NETWORK_ERROR", Message: fmt.Sprintf("无法连接久火：%v", lastErr),
		Suggest: SuggestFor(ExitUnavailable)}
}

// do 执行一次请求；返回是否值得重试。
func (c *Client) do(ctx context.Context, endpoint string, payload []byte, traceID string) (*Result, bool, error) {
	req, err := http.NewRequestWithContext(ctx, http.MethodPost, endpoint, bytes.NewReader(payload))
	if err != nil {
		return nil, false, err
	}
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Accept", "application/json")
	req.Header.Set("Accept-Language", "zh-CN")
	req.Header.Set(HeaderAPIKey, c.cfg.APIToken)
	if c.cfg.OrgID != "" {
		req.Header.Set(HeaderOrgID, c.cfg.OrgID)
	}
	req.Header.Set(HeaderAgentName, headerValue(AgentName(c.cfg.AgentName)))
	req.Header.Set(HeaderClientID, ClientID())
	req.Header.Set(HeaderCLIVersion, c.version)
	req.Header.Set(HeaderTraceID, traceID)
	if c.confirmToken != "" {
		req.Header.Set(HeaderConfirmToken, c.confirmToken)
	}
	if c.userPrompt != "" {
		req.Header.Set(HeaderUserPrompt, url.QueryEscape(c.userPrompt))
	}
	if c.verbose {
		fmt.Fprintf(os.Stderr, "→ POST %s trace=%s body=%s\n", endpoint, traceID, truncate(string(payload), 2000))
	}
	resp, err := c.httpClient.Do(req)
	if err != nil {
		return nil, true, err
	}
	defer resp.Body.Close()
	raw, err := io.ReadAll(resp.Body)
	if err != nil {
		return nil, true, err
	}
	if c.verbose {
		fmt.Fprintf(os.Stderr, "← %d trace=%s body=%s\n", resp.StatusCode, resp.Header.Get(HeaderTraceID), truncate(string(raw), 2000))
	}
	if resp.StatusCode == http.StatusTooManyRequests {
		// 限流不自动重试：重试只会放大服务端压力，交给 Agent 按 Retry-After 决定是否稍后再执行一次
		result := parse(resp, raw, traceID)
		if s, convErr := strconv.Atoi(resp.Header.Get("Retry-After")); convErr == nil && s > 0 {
			result.RetryAfter = s
		}
		return result, false, nil
	}
	if resp.StatusCode == http.StatusBadGateway || resp.StatusCode == http.StatusServiceUnavailable ||
		resp.StatusCode == http.StatusGatewayTimeout {
		parsed := parse(resp, raw, traceID)
		// 风控 fail-closed 拒绝（87030）不是网关抖动，自动重试只会放大风控依赖压力，直接返回由 Agent 决定。
		if parsed.Code == CodeRiskUnavailable || parsed.Code == CodeRiskRateLimited || parsed.Code == CodeRiskBlocked {
			return parsed, false, nil
		}
		return parsed, true, nil
	}
	return parse(resp, raw, traceID), false, nil
}

// parse 解析 BaseResult；非 JSON 响应转换为失败结果。
func parse(resp *http.Response, raw []byte, traceID string) *Result {
	result := &Result{HTTPStatus: resp.StatusCode, TraceID: traceID}
	if t := resp.Header.Get(HeaderTraceID); t != "" {
		result.TraceID = t
	}
	result.OrgID = resp.Header.Get(HeaderOrgID)
	if name, err := url.QueryUnescape(resp.Header.Get(HeaderOrgName)); err == nil {
		result.OrgName = name
	}
	if err := json.Unmarshal(raw, result); err != nil {
		result.Success = false
		result.Code = resp.StatusCode
		result.Msg = fmt.Sprintf("服务端返回非 JSON 响应（HTTP %d）：%s", resp.StatusCode, truncate(string(raw), 300))
	}
	return result
}

// AgentName 识别调用方 Agent：配置优先（只认支持列表中的名称），其次按环境变量推断，都识别不出时为 Other。
func AgentName(configured string) string {
	if name, ok := config.NormalizeAgentName(configured); ok {
		return name
	}
	switch {
	case os.Getenv("CLAUDECODE") != "" || os.Getenv("CLAUDE_CODE_ENTRYPOINT") != "":
		return "Claude Code"
	case os.Getenv("CODEX_SANDBOX") != "" || os.Getenv("CODEX_HOME") != "":
		return "Codex"
	case os.Getenv("WORKBUDDY") != "":
		return "WorkBuddy"
	default:
		return config.AgentOther
	}
}

// headerValue 对含非 ASCII 字符的请求头值做 UTF-8 百分号编码：请求头按 ISO-8859-1 传输，
// 中文原样发送会被服务端请求防火墙拒绝；服务端按 URL 编码解码。
func headerValue(value string) string {
	for i := 0; i < len(value); i++ {
		if value[i] < 0x20 || value[i] >= 0x7f {
			return url.PathEscape(value)
		}
	}
	return value
}

// ClientID 是本机指纹：sha256(主机名 + 用户名 + 系统) 前 32 位，仅用于审计归属。
func ClientID() string {
	host, _ := os.Hostname()
	name := ""
	if u, err := user.Current(); err == nil {
		name = u.Username
	}
	sum := sha256.Sum256([]byte(host + "|" + name + "|" + runtime.GOOS))
	return hex.EncodeToString(sum[:])[:32]
}

func newTraceID() string {
	b := make([]byte, 12)
	if _, err := rand.Read(b); err != nil {
		return fmt.Sprintf("tr_%d", time.Now().UnixNano())
	}
	return "tr_" + hex.EncodeToString(b)
}

func isLocalHost(host string) bool {
	return host == "localhost" || host == "127.0.0.1" || host == "::1" || strings.HasSuffix(host, ".localhost")
}

func truncate(s string, n int) string {
	if len(s) <= n {
		return s
	}
	return s[:n] + "…"
}
