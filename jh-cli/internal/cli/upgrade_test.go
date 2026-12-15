package cli

import (
	"errors"
	"net/http"
	"net/http/httptest"
	"strings"
	"sync"
	"testing"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/config"
)

// 最新版本指向仍是 0.3.0、服务端最低版本已是 0.4.0：升级应去下载 0.4.0，而不是提示“已是最新”。
func TestUpgradeGoesToMinimumWhenLatestIsBehind(t *testing.T) {
	var mu sync.Mutex
	var downloads []string
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		switch {
		case strings.HasSuffix(r.URL.Path, "/meta/orgs"):
			_, _ = w.Write([]byte(`{"success":true,"code":200,"data":[{"orgId":"11","orgName":"A","authorized":true,"status":"AVAILABLE"}]}`))
		case strings.HasSuffix(r.URL.Path, "/meta/version"):
			_, _ = w.Write([]byte(`{"success":true,"code":200,"data":{"latestVersion":"0.3.0","minSupportedVersion":"0.4.0","downloadUrl":"` +
				"http://" + r.Host + `/releases"}}`))
		default:
			mu.Lock()
			downloads = append(downloads, r.URL.Path)
			mu.Unlock()
			w.WriteHeader(http.StatusNotFound)
		}
	}))
	t.Cleanup(srv.Close)
	t.Setenv(config.EnvHome, t.TempDir())
	t.Setenv(config.EnvBaseURL, srv.URL)
	t.Setenv(config.EnvAPIToken, "jf_test")
	t.Setenv(config.EnvProfile, "")

	a := testApp("")
	a.version = "0.3.0"
	cmd := a.upgradeCmd()
	cmd.SetArgs(nil)
	err := cmd.Execute()
	var ee *exitError
	if !errors.As(err, &ee) || ee.code != client.ExitGeneral {
		t.Fatalf("下载失败应返回升级失败：%v", err)
	}
	mu.Lock()
	defer mu.Unlock()
	if len(downloads) == 0 || !strings.Contains(downloads[0], "/releases/0.4.0/") {
		t.Fatalf("应下载 0.4.0：%v", downloads)
	}
}
