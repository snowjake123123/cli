package cli

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"net/url"
	"os"
	"strings"
	"sync"
	"testing"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/config"
)

// tokenServer 模拟升级后的服务端：每个令牌只属于一个组织，业务请求的组织与令牌不一致时返回 87027。
type tokenServer struct {
	agent string // 最近一次业务请求上报的助手名称
	mu    sync.Mutex
	orgs  map[string][2]string // 令牌 → {组织ID, 组织名}
	users map[string]string    // 令牌 → 组织用户 ID（未设置时都是用户 u1）
	busy  map[string]bool      // 查询时返回“服务繁忙”的令牌
	hits  []string             // 业务请求收到的 “组织:令牌”
}

func newTokenServer(t *testing.T, orgs map[string][2]string) *tokenServer {
	t.Helper()
	s := &tokenServer{orgs: orgs, users: map[string]string{}, busy: map[string]bool{}}
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		token := r.Header.Get(client.HeaderAPIKey)
		s.mu.Lock()
		org, ok := s.orgs[token]
		user, busy := s.users[token], s.busy[token]
		s.mu.Unlock()
		if user == "" {
			user = "u1"
		}
		if busy {
			w.WriteHeader(http.StatusServiceUnavailable)
			_, _ = w.Write([]byte(`{"success":false,"code":87022,"msg":"久火服务繁忙"}`))
			return
		}
		if !ok {
			w.WriteHeader(http.StatusUnauthorized)
			_, _ = w.Write([]byte(`{"success":false,"code":87002,"msg":"令牌无效"}`))
			return
		}
		if strings.HasSuffix(r.URL.Path, "/meta/orgs") {
			_, _ = w.Write([]byte(`{"success":true,"code":200,"data":[{"orgId":"` + org[0] + `","userId":"` + user + `","orgName":"` + org[1] +
				`","tenantName":"T","authorized":true,"status":"AVAILABLE"}]}`))
			return
		}
		reqOrg := r.Header.Get(client.HeaderOrgID)
		s.mu.Lock()
		s.hits = append(s.hits, reqOrg+":"+token)
		s.agent = r.Header.Get(client.HeaderAgentName)
		s.mu.Unlock()
		if reqOrg != org[0] {
			w.WriteHeader(http.StatusForbidden)
			_, _ = w.Write([]byte(`{"success":false,"code":87027,"msg":"该令牌属于其他组织"}`))
			return
		}
		w.Header().Set(client.HeaderOrgID, reqOrg)
		_, _ = w.Write([]byte(`{"success":true,"code":200,"data":{}}`))
	}))
	t.Cleanup(srv.Close)
	t.Setenv(config.EnvHome, t.TempDir())
	t.Setenv(config.EnvBaseURL, srv.URL)
	t.Setenv(config.EnvAPIToken, "")
	t.Setenv(config.EnvLegacyOrgID, "")
	t.Setenv(config.EnvProfile, "")
	return s
}

func (s *tokenServer) businessHits() []string {
	s.mu.Lock()
	defer s.mu.Unlock()
	return append([]string(nil), s.hits...)
}

func tryAddToken(token string) error {
	cmd := testApp("").configCmd()
	cmd.SilenceErrors, cmd.SilenceUsage = true, true
	cmd.SetArgs([]string{"add-token", token})
	return cmd.Execute()
}

func addTokenCmd(t *testing.T, token string) {
	t.Helper()
	if err := tryAddToken(token); err != nil {
		t.Fatalf("add-token %s: %v", token, err)
	}
}

func savedTokens(t *testing.T) []config.OrgToken {
	t.Helper()
	f, err := config.Load()
	if err != nil {
		t.Fatal(err)
	}
	if p := f.Profiles[config.DefaultProfile]; p != nil {
		return p.Tokens
	}
	return nil
}

// 多个组织的令牌共存：按 --org-id 选用对应令牌。
func TestTokensCoexistAndAreChosenByOrg(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_a": {"11", "电子"}, "jf_b": {"22", "生物"}})
	addTokenCmd(t, "jf_a")
	addTokenCmd(t, "jf_b")
	if got := savedTokens(t); len(got) != 2 || got[0].OrgName != "电子" || got[1].OrgID != "22" {
		t.Fatalf("应保存两个组织的令牌：%+v", got)
	}
	for _, org := range []string{"11", "22", "11"} {
		if res, err := testApp(org).post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil || !res.Success {
			t.Fatalf("org %s: %v", org, err)
		}
	}
	if hits := s.businessHits(); strings.Join(hits, ",") != "11:jf_a,22:jf_b,11:jf_a" {
		t.Fatalf("应按组织选令牌：%v", hits)
	}
}

// 同组织同用户已有有效令牌：不保存新令牌，原令牌不动；重复保存同一个令牌不算冲突。
func TestSecondTokenOfSameOrgUserIsRejected(t *testing.T) {
	newTokenServer(t, map[string][2]string{"jf_w": {"11", "电子"}, "jf_d": {"11", "电子"}})
	addTokenCmd(t, "jf_w")
	addTokenCmd(t, "jf_w")
	if err := tryAddToken("jf_d"); err == nil {
		t.Fatal("应拒绝第二个令牌")
	}
	if got := savedTokens(t); len(got) != 1 || got[0].APIToken != "jf_w" {
		t.Fatalf("应保留原令牌：%+v", got)
	}
}

// 旧令牌已销毁：移除旧令牌后保存新令牌。
func TestRevokedTokenCanBeReplaced(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_w": {"11", "电子"}, "jf_d": {"11", "电子"}})
	addTokenCmd(t, "jf_w")
	s.mu.Lock()
	delete(s.orgs, "jf_w")
	s.mu.Unlock()
	addTokenCmd(t, "jf_d")
	if got := savedTokens(t); len(got) != 1 || got[0].APIToken != "jf_d" {
		t.Fatalf("应换成新令牌：%+v", got)
	}
}

// 同组织的另一个用户：不算重复，按原规则替换。
func TestOtherUserInSameOrgReplaces(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_w": {"11", "电子"}, "jf_x": {"11", "电子"}})
	s.users["jf_x"] = "u2"
	addTokenCmd(t, "jf_w")
	addTokenCmd(t, "jf_x")
	if got := savedTokens(t); len(got) != 1 || got[0].APIToken != "jf_x" {
		t.Fatalf("应换成另一用户的令牌：%+v", got)
	}
}

// 确认不了旧令牌状态：不保存新令牌，也不移除旧令牌。
func TestUnknownOldTokenStateKeepsIt(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_w": {"11", "电子"}, "jf_d": {"11", "电子"}})
	addTokenCmd(t, "jf_w")
	s.mu.Lock()
	s.busy["jf_w"] = true
	s.mu.Unlock()
	if err := tryAddToken("jf_d"); err == nil {
		t.Fatal("确认不了旧令牌时不应保存")
	}
	if got := savedTokens(t); len(got) != 1 || got[0].APIToken != "jf_w" {
		t.Fatalf("应保留原令牌：%+v", got)
	}
}

// 令牌失效：配置文件里不留任何副本，包括旧版单令牌字段。
func TestRejectedLegacyTokenLeavesNoCopy(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_old": {"22", "生物"}})
	f := &config.File{Current: "default", Profiles: map[string]*config.Profile{"default": {APIToken: "jf_old"}}}
	if err := config.Save(f); err != nil {
		t.Fatal(err)
	}
	if _, err := testApp("22").post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil {
		t.Fatal(err)
	}
	s.mu.Lock()
	delete(s.orgs, "jf_old")
	s.mu.Unlock()
	if _, err := testApp("22").post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil {
		t.Fatal(err)
	}
	loaded, _ := config.Load()
	if p := loaded.Profiles["default"]; len(p.Tokens) != 0 || p.APIToken != "" {
		t.Fatalf("失效令牌应全部移除：%+v", p)
	}
}

// 本机没有该组织的令牌：不发请求，不拿别的组织的令牌代替。
func TestMissingOrgTokenIsRejectedLocally(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_a": {"11", "电子"}})
	addTokenCmd(t, "jf_a")
	_, err := testApp("22").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	var ce *client.CLIError
	if !errors.As(err, &ce) || ce.Code != "ORG_TOKEN_MISSING" || !strings.Contains(ce.Message, "电子") || !strings.Contains(ce.Suggest, "由你") {
		t.Fatalf("应提示缺该组织令牌：%+v", err)
	}
	if len(s.businessHits()) != 0 {
		t.Fatalf("不应发业务请求：%v", s.businessHits())
	}
}

// 服务端说令牌不属于该组织（或已销毁）：从本机移除该组织的令牌，其他组织不受影响。
func TestRejectedTokenIsDroppedLocally(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_a": {"11", "电子"}, "jf_b": {"22", "生物"}})
	addTokenCmd(t, "jf_a")
	addTokenCmd(t, "jf_b")
	// 服务端把 jf_a 销毁
	s.mu.Lock()
	delete(s.orgs, "jf_a")
	s.mu.Unlock()
	res, err := testApp("11").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	if err != nil || res.Success || res.Code != client.CodeTokenInvalid {
		t.Fatalf("应返回令牌无效：%+v %v", res, err)
	}
	if got := savedTokens(t); len(got) != 1 || got[0].OrgID != "22" {
		t.Fatalf("应只移除组织 11 的令牌：%+v", got)
	}
}

// 0.4.0 以前保存的单个令牌：首次使用时按服务端绑定的组织迁入，原值保留便于降级。
func TestLegacyTokenIsMigratedToItsOrg(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_old": {"22", "生物"}})
	f := &config.File{Current: "default", Profiles: map[string]*config.Profile{"default": {APIToken: "jf_old"}}}
	if err := config.Save(f); err != nil {
		t.Fatal(err)
	}
	if _, err := testApp("22").post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil {
		t.Fatal(err)
	}
	loaded, _ := config.Load()
	p := loaded.Profiles["default"]
	if len(p.Tokens) != 1 || p.Tokens[0].OrgID != "22" || p.APIToken != "jf_old" {
		t.Fatalf("应迁入组织 22 并保留旧值：%+v", p)
	}
	_, err := testApp("11").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	var ce *client.CLIError
	if !errors.As(err, &ce) || ce.Code != "ORG_TOKEN_MISSING" {
		t.Fatalf("旧令牌不应用于其他组织：%v", err)
	}
	if hits := s.businessHits(); len(hits) != 1 {
		t.Fatalf("hits=%v", hits)
	}
}

// org list 只列本机有令牌的组织，失效的标记出来并移除。
func TestOrgListShowsLocalTokens(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_a": {"11", "电子"}, "jf_b": {"22", "生物"}})
	addTokenCmd(t, "jf_a")
	addTokenCmd(t, "jf_b")
	s.mu.Lock()
	delete(s.orgs, "jf_b")
	s.mu.Unlock()
	orgs, res, err := testApp("").listOrgs(context.Background())
	if err != nil || !res.Success || len(orgs) != 2 {
		t.Fatalf("orgs=%+v err=%v", orgs, err)
	}
	if !orgs[0].Authorized || orgs[1].Status != orgStatusTokenInvalid {
		t.Fatalf("组织 22 应标记令牌失效：%+v", orgs)
	}
	if got := savedTokens(t); len(got) != 1 || got[0].OrgID != "11" {
		t.Fatalf("失效令牌应从本机移除：%+v", got)
	}
}

// 元信息命令（版本、身份）不要求用户原话：upgrade、doctor 才能正常用。
func TestMetaCallsDoNotNeedPrompt(t *testing.T) {
	newTokenServer(t, map[string][2]string{"jf_a": {"11", "电子"}})
	addTokenCmd(t, "jf_a")
	a := testApp("")
	a.prompt = ""
	if res, err := a.versionInfo(context.Background()); err != nil || !res.Success {
		t.Fatalf("版本查询不应要求原话：%v", err)
	}
}

// 旧版单令牌字段不能覆盖该组织已有的令牌，并随之清除。
func TestLegacyTokenNeverOverwritesOrgToken(t *testing.T) {
	newTokenServer(t, map[string][2]string{"jf_old": {"11", "电子"}, "jf_new": {"11", "电子"}})
	f := &config.File{Current: "default", Profiles: map[string]*config.Profile{"default": {APIToken: "jf_old",
		Tokens: []config.OrgToken{{OrgID: "11", OrgName: "电子", APIToken: "jf_new"}}}}}
	if err := config.Save(f); err != nil {
		t.Fatal(err)
	}
	for i := 0; i < 2; i++ {
		if _, err := testApp("11").post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil {
			t.Fatal(err)
		}
	}
	loaded, _ := config.Load()
	if p := loaded.Profiles["default"]; len(p.Tokens) != 1 || p.Tokens[0].APIToken != "jf_new" || p.APIToken != "" {
		t.Fatalf("应保留新令牌并清除旧字段：%+v", p)
	}
}

// 换一套配置也不能在同一服务器上装同组织同用户的第二个令牌。
func TestProfileCannotBypassOneTokenPerMachine(t *testing.T) {
	newTokenServer(t, map[string][2]string{"jf_w": {"11", "电子"}, "jf_d": {"11", "电子"}})
	addTokenCmd(t, "jf_w")
	a := testApp("")
	a.profile = "doubao"
	cmd := a.configCmd()
	cmd.SilenceErrors, cmd.SilenceUsage = true, true
	cmd.SetArgs([]string{"add-token", "jf_d"})
	if err := cmd.Execute(); err == nil {
		t.Fatal("应拒绝")
	}
	loaded, _ := config.Load()
	if p := loaded.Profiles["doubao"]; p != nil && len(p.Tokens) != 0 {
		t.Fatalf("不应保存：%+v", p)
	}
}

// 连接其他服务器的配置互不影响（如测试环境与生产环境）。
func TestProfileOfOtherServerIsIgnored(t *testing.T) {
	newTokenServer(t, map[string][2]string{"jf_d": {"11", "电子"}})
	base := os.Getenv(config.EnvBaseURL)
	t.Setenv(config.EnvBaseURL, "")
	f := &config.File{Current: "test", Profiles: map[string]*config.Profile{
		"prod": {BaseURL: "https://other.example.com", Tokens: []config.OrgToken{{OrgID: "11", OrgName: "电子", APIToken: "jf_prod"}}},
		"test": {BaseURL: base}}}
	if err := config.Save(f); err != nil {
		t.Fatal(err)
	}
	addTokenCmd(t, "jf_d")
	loaded, _ := config.Load()
	if len(loaded.Profiles["prod"].Tokens) != 1 || len(loaded.Profiles["test"].Tokens) != 1 {
		t.Fatalf("两套配置应各有令牌：%+v", loaded.Profiles)
	}
}

// 命令声明的助手名称优先于共用的配置，不支持的记为 Other。
func TestAgentFlagOverridesSharedConfig(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_a": {"11", "电子"}})
	addTokenCmd(t, "jf_a")
	f, _ := config.Load()
	f.Profiles["default"].AgentName = "WorkBuddy"
	if err := config.Save(f); err != nil {
		t.Fatal(err)
	}
	for flag, want := range map[string]string{"doubao": "豆包", "不存在的助手": "Other"} {
		a := testApp("11")
		a.agent = flag
		if _, err := a.post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil {
			t.Fatal(err)
		}
		s.mu.Lock()
		got, _ := url.QueryUnescape(s.agent)
		s.mu.Unlock()
		if got != want {
			t.Fatalf("--agent %q 应上报 %q，实际 %q", flag, want, got)
		}
	}
}

// 业务命令不带助手名称：不发请求，提示补上；元信息命令不要求。
func TestBusinessCallRequiresAgent(t *testing.T) {
	s := newTokenServer(t, map[string][2]string{"jf_a": {"11", "电子"}})
	addTokenCmd(t, "jf_a")
	a := testApp("11")
	a.agent = " "
	_, err := a.post(context.Background(), call{action: "customer.list", path: "customer/list"})
	var ce *client.CLIError
	if !errors.As(err, &ce) || ce.Code != "AGENT_REQUIRED" || ce.Exit != client.ExitBadArgs || !strings.Contains(ce.Suggest, "豆包") {
		t.Fatalf("应要求助手名称：%+v", err)
	}
	if len(s.businessHits()) != 0 {
		t.Fatalf("不应发业务请求：%v", s.businessHits())
	}
	if res, err := a.versionInfo(context.Background()); err != nil || !res.Success {
		t.Fatalf("元信息命令不应要求助手名称：%v", err)
	}
}
