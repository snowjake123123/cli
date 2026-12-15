package cli

import (
	"context"
	"errors"
	"net/http"
	"net/http/httptest"
	"net/url"
	"os"
	"path/filepath"
	"strings"
	"sync"
	"testing"
	"time"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/config"
)

// orgServer 模拟服务端：/meta/orgs 返回 orgsJSON；其他接口记录收到的组织头，并像真实服务端一样回传组织。
type orgServer struct {
	mu         sync.Mutex
	hits       []string // 业务接口收到的组织头
	lastPrompt string   // 业务接口最后收到的用户原始指令
}

func newOrgServer(t *testing.T, orgsJSON string) *orgServer {
	t.Helper()
	s := &orgServer{}
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		if strings.HasSuffix(r.URL.Path, "/meta/orgs") {
			_, _ = w.Write([]byte(`{"success":true,"code":200,"data":` + orgsJSON + `}`))
			return
		}
		org := r.Header.Get(client.HeaderOrgID)
		prompt, _ := url.QueryUnescape(r.Header.Get(client.HeaderUserPrompt))
		s.mu.Lock()
		s.lastPrompt = prompt
		s.hits = append(s.hits, org)
		s.mu.Unlock()
		if org == "" {
			w.WriteHeader(http.StatusBadRequest)
			_, _ = w.Write([]byte(`{"success":false,"code":87003,"msg":"缺少组织"}`))
			return
		}
		w.Header().Set(client.HeaderOrgID, org)
		w.Header().Set(client.HeaderOrgName, url.QueryEscape("组织"+org))
		_, _ = w.Write([]byte(`{"success":true,"code":200,"data":{"orgId":"` + org + `"}}`))
	}))
	t.Cleanup(srv.Close)
	home := t.TempDir()
	t.Setenv(config.EnvHome, home)
	t.Setenv(config.EnvBaseURL, srv.URL)
	t.Setenv(config.EnvAPIToken, "jf_test")
	t.Setenv(config.EnvLegacyOrgID, "")
	t.Setenv(config.EnvProfile, "")
	return s
}

func (s *orgServer) businessHits() []string {
	s.mu.Lock()
	defer s.mu.Unlock()
	return append([]string(nil), s.hits...)
}

func testApp(orgID string) *app {
	return &app{version: "0.4.0-test", timeout: 5 * time.Second, orgID: orgID, prompt: "看下最近的客户", agent: "Codex"}
}

func configFileExists(t *testing.T) bool {
	t.Helper()
	_, err := os.Stat(filepath.Join(os.Getenv(config.EnvHome), "config.yaml"))
	return err == nil
}

func requireOrgError(t *testing.T, err error, wantInMessage ...string) {
	t.Helper()
	var ce *client.CLIError
	if !errors.As(err, &ce) || ce.Code != "ORG_REQUIRED" || ce.Exit != client.ExitBadArgs {
		t.Fatalf("应返回 ORG_REQUIRED：%v", err)
	}
	for _, w := range wantInMessage {
		if !strings.Contains(ce.Message, w) {
			t.Fatalf("错误应列出 %q：%s", w, ce.Message)
		}
	}
}

// 单组织也不自动选：返回该组织让 Agent 加 --org-id 重跑，不发业务请求、不写配置。
func TestSingleOrgIsNotAutoSelected(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true},{"orgId":"22","orgName":"B","authorized":false,"status":"USER_DISABLED"}]`)
	_, err := testApp("").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	requireOrgError(t, err, "A（", "ID 11")
	if len(s.businessHits()) != 0 || configFileExists(t) {
		t.Fatalf("不应发业务请求或写配置：hits=%v", s.businessHits())
	}
}

func TestMultipleOrgsAreListed(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true},{"orgId":"22","orgName":"B","authorized":true}]`)
	_, err := testApp("").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	requireOrgError(t, err, "A（", "B（")
	if len(s.businessHits()) != 0 {
		t.Fatalf("不应发业务请求：%v", s.businessHits())
	}
}

// 写操作的确认也必须带组织：CLI 本地拦下，不发请求。
func TestConfirmWithoutOrgIsRejectedLocally(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true}]`)
	a := testApp("")
	a.confirm = "ct_x"
	_, err := a.post(context.Background(), call{action: "customer.create", path: "customer/create", write: true})
	requireOrgError(t, err)
	if len(s.businessHits()) != 0 {
		t.Fatalf("不应发写请求：%v", s.businessHits())
	}
}

// --org-id 只对本条命令生效，不保存：下一条不带组织的命令仍要求指定。
func TestOrgFlagIsNotRemembered(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true},{"orgId":"22","orgName":"B","authorized":true}]`)
	res, err := testApp("22").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	if err != nil || !res.Success {
		t.Fatalf("err=%v", err)
	}
	if res.OrgID != "22" || res.OrgName != "组织22" {
		t.Fatalf("应带回服务端组织：%q %q", res.OrgID, res.OrgName)
	}
	if configFileExists(t) {
		t.Fatal("--org-id 不应写入配置")
	}
	_, err = testApp("").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	requireOrgError(t, err)
	if hits := s.businessHits(); len(hits) != 1 || hits[0] != "22" {
		t.Fatalf("hits=%v", hits)
	}
}

// 旧版留下的环境变量与配置文件 org_id 不再生效。
func TestLegacyOrgSettingsAreIgnored(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true}]`)
	t.Setenv(config.EnvLegacyOrgID, "11")
	f := &config.File{Current: "default", Profiles: map[string]*config.Profile{"default": {LegacyOrgID: "11"}}}
	if err := config.Save(f); err != nil {
		t.Fatal(err)
	}
	_, err := testApp("").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	requireOrgError(t, err)
	if len(s.businessHits()) != 0 {
		t.Fatalf("不应用旧组织发请求：%v", s.businessHits())
	}
}

// 同一台电脑两个工作空间并发用不同组织：各自请求带各自组织，互不覆盖。
func TestConcurrentSpacesDoNotShareOrg(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true},{"orgId":"22","orgName":"B","authorized":true}]`)
	var wg sync.WaitGroup
	errs := make(chan string, 40)
	for i := 0; i < 20; i++ {
		for _, org := range []string{"11", "22"} {
			wg.Add(1)
			go func(org string) {
				defer wg.Done()
				res, err := testApp(org).post(context.Background(), call{action: "customer.list", path: "customer/list"})
				if err != nil || res.OrgID != org {
					errs <- org
				}
			}(org)
		}
	}
	wg.Wait()
	close(errs)
	if len(errs) > 0 || len(s.businessHits()) != 40 {
		t.Fatalf("串组织：%d 次不符，共 %d 次请求", len(errs), len(s.businessHits()))
	}
}

// 版本查询（upgrade、doctor 用）不指定组织时借用可用组织，且不保存。
func TestVersionInfoBorrowsOrgWithoutSaving(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":false},{"orgId":"22","orgName":"B","authorized":true}]`)
	res, err := testApp("").versionInfo(context.Background())
	if err != nil || !res.Success {
		t.Fatalf("err=%v", err)
	}
	if hits := s.businessHits(); len(hits) != 1 || hits[0] != "22" {
		t.Fatalf("应借用可用组织 22：%v", hits)
	}
	if configFileExists(t) {
		t.Fatal("不应写配置")
	}
}

func TestOrgUseIsRemoved(t *testing.T) {
	newOrgServer(t, `[]`)
	cmd := testApp("").orgCmd()
	cmd.SetArgs([]string{"use", "11"})
	err := cmd.Execute()
	var ee *exitError
	if !errors.As(err, &ee) || ee.code != client.ExitBadArgs {
		t.Fatalf("org use 应提示已移除：%v", err)
	}
	if configFileExists(t) {
		t.Fatal("不应写配置")
	}
}

func TestInstallBaseFromDownloadURL(t *testing.T) {
	for _, in := range []string{"https://erp.jiufire.com/agent-cli/releases", "https://erp.jiufire.com/agent-cli/releases/"} {
		if got := installBase(in); got != "https://erp.jiufire.com/agent-cli" {
			t.Fatalf("%s → %s", in, got)
		}
	}
}

// 本地报错（组织缺失、org use 已移除）的建议同样只写给 Agent：提到命令必须说明由 Agent 执行。
func TestLocalSuggestionsAreForAgent(t *testing.T) {
	for _, s := range []string{skillOutdatedHint} {
		if strings.Contains(s, "jiufire ") && !strings.Contains(s, "由你") {
			t.Fatalf("提到命令却没说明由 Agent 执行：%s", s)
		}
	}
	newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true},{"orgId":"22","orgName":"B","authorized":true}]`)
	_, err := testApp("").post(context.Background(), call{action: "customer.list", path: "customer/list"})
	var ce *client.CLIError
	if !errors.As(err, &ce) || strings.Contains(ce.Message, "--org-id") || !strings.Contains(ce.Suggest, "由你") {
		t.Fatalf("message 给用户看不应含参数，suggest 应写给 Agent：%+v", ce)
	}
}

// 业务命令必须带用户原话；带上后原样（截断到 300 字）传给服务端。
func TestPromptIsRequiredAndSent(t *testing.T) {
	s := newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true}]`)
	a := testApp("11")
	a.prompt = ""
	_, err := a.post(context.Background(), call{action: "customer.list", path: "customer/list"})
	var ce *client.CLIError
	if !errors.As(err, &ce) || ce.Code != "PROMPT_REQUIRED" || !strings.Contains(ce.Suggest, "由你") {
		t.Fatalf("应要求原始指令：%v", err)
	}
	if len(s.businessHits()) != 0 {
		t.Fatal("缺原始指令不应发请求")
	}
	a.prompt = "帮我看下 ACME & Co 最近的跟进+报价"
	if _, err := a.post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil {
		t.Fatal(err)
	}
	if s.lastPrompt != a.prompt {
		t.Fatalf("服务端收到 %q", s.lastPrompt)
	}
	a.prompt = strings.Repeat("询", 400)
	if _, err := a.post(context.Background(), call{action: "customer.list", path: "customer/list"}); err != nil {
		t.Fatal(err)
	}
	if n := len([]rune(s.lastPrompt)); n != client.UserPromptMaxRunes {
		t.Fatalf("应截断到 %d 字，实际 %d", client.UserPromptMaxRunes, n)
	}
}

// 组织列表等元命令不需要原始指令。
func TestMetaCommandsDoNotNeedPrompt(t *testing.T) {
	newOrgServer(t, `[{"orgId":"11","orgName":"A","authorized":true}]`)
	a := testApp("")
	a.prompt = ""
	if _, _, err := a.listOrgs(context.Background()); err != nil {
		t.Fatalf("org list 不应要求原始指令：%v", err)
	}
}
