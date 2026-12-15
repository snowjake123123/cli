package cli

import (
	"archive/tar"
	"compress/gzip"
	"context"
	"crypto/sha256"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"strings"
	"time"

	"github.com/spf13/cobra"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/output"
)

// upgradeCmd 自更新：读取服务端版本信息，下载对应平台产物，校验 SHA-256 后原子替换。
func (a *app) upgradeCmd() *cobra.Command {
	var force bool
	cmd := &cobra.Command{
		Use:   "upgrade",
		Short: "升级到服务端公布的最新版本，至少升到服务端要求的最低版本（校验 SHA-256 后替换自身）",
		Args:  cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			res, err := a.versionInfo(cmd.Context())
			if err != nil {
				return a.failLocal("upgrade", err)
			}
			if !res.Success {
				return a.invokeResult(cmd, "meta.version", res)
			}
			var v struct {
				LatestVersion       string `json:"latestVersion"`
				MinSupportedVersion string `json:"minSupportedVersion"`
				DownloadURL         string `json:"downloadUrl"`
			}
			_ = json.Unmarshal(res.Data, &v)
			target := upgradeTarget(v.LatestVersion, v.MinSupportedVersion)
			if target == "" || v.DownloadURL == "" {
				return a.failLocal("upgrade", &client.CLIError{Exit: client.ExitGeneral, Code: "NO_RELEASE",
					Message: "久火服务端没有提供可升级的版本或下载地址，暂时无法升级",
					Suggest: "用大白话告诉用户暂时无法升级、请联系久火管理员；不要重试"})
			}
			if !force && !versionLess(a.version, target) {
				data, _ := json.Marshal(map[string]string{"version": a.version, "latest": target, "status": "已是最新"})
				output.Print(&output.Envelope{OK: true, Action: "upgrade", Data: data}, a.outputOptions())
				return nil
			}
			if runtime.GOOS == "windows" {
				return a.failLocal("upgrade", &client.CLIError{Exit: client.ExitGeneral, Code: "UNSUPPORTED",
					Message: "Windows 暂不支持自更新",
					Suggest: "由你重新执行安装命令完成升级（会覆盖旧版本）：powershell -NoProfile -ExecutionPolicy Bypass -Command \"$env:JIUFIRE_CLI_VERSION='" +
						target + "'; irm " + installBase(v.DownloadURL) + "/install.ps1 | iex\"，之后执行 jiufire skill install 更新技能；不要让用户手动下载"})
			}
			if err := selfUpdate(v.DownloadURL, strings.TrimPrefix(target, "v")); err != nil {
				return a.failLocal("upgrade", &client.CLIError{Exit: client.ExitGeneral, Code: "UPGRADE_FAILED", Message: err.Error()})
			}
			skills := refreshSkills()
			data, _ := json.Marshal(map[string]any{"from": a.version, "to": target, "status": "已升级", "skills": skills})
			output.Print(&output.Envelope{OK: true, Action: "upgrade", Data: data, Hints: []string{
				"已用新版本刷新本机 Claude Code / Codex 目录里的久火技能（见 data.skills）。你的技能装在其他目录（WorkBuddy、Accio 等）时，" +
					"由你执行 jiufire skill install --dir <你的技能目录>，或执行 jiufire skill show 重新阅读；然后重跑原命令。不需要用户操作。"}},
				a.outputOptions())
			return nil
		},
	}
	cmd.Flags().BoolVar(&force, "force", false, "即使已是最新也重新安装")
	return cmd
}

// upgradeTarget 升级目标：服务端公布的最新版本，但不低于服务端要求的最低版本。
// 最新版本指向（latest.txt）可能晚于最低版本调整，只按最新版本升级会“已是最新”却仍被拒绝。
func upgradeTarget(latest, minSupported string) string {
	latest, minSupported = strings.TrimSpace(latest), strings.TrimSpace(minSupported)
	if latest == "" || versionLess(latest, minSupported) {
		return minSupported
	}
	return latest
}

// refreshSkills 升级后用新版本的可执行文件重新安装技能（新技能内嵌在新版本里），让 Agent 读到与新版本一致的规则。
// 失败不影响升级结果，只在返回中说明。
func refreshSkills() any {
	exe, err := os.Executable()
	if err != nil {
		return "未能定位新版本：" + err.Error()
	}
	out, err := exec.Command(exe, "skill", "install").Output()
	var env struct {
		Data struct {
			Results json.RawMessage `json:"results"`
		} `json:"data"`
	}
	if json.Unmarshal(out, &env) != nil || len(env.Data.Results) == 0 {
		if err != nil {
			return "技能刷新失败：" + err.Error()
		}
		return "技能刷新结果无法解析"
	}
	return env.Data.Results
}

// installBase 由版本下载根（…/agent-cli/releases）得到安装脚本所在地址。
func installBase(downloadURL string) string {
	return strings.TrimSuffix(strings.TrimRight(downloadURL, "/"), "/releases")
}

// versionInfo 查询服务端公布的 CLI 版本。版本接口只是服务端的协议要求带组织，与组织数据无关：
// 未指定 --org-id 时借用本机任一可用组织（及其令牌），不保存、不读取任何业务数据，保证 upgrade、doctor 不指定组织也能用。
func (a *app) versionInfo(ctx context.Context) (*client.Result, error) {
	c := call{action: "meta.version", path: "meta/version"}
	if a.orgID != "" {
		return a.post(ctx, c)
	}
	orgs, res, err := a.listOrgs(ctx)
	if err != nil || !res.Success {
		return res, err
	}
	usable := usableOrgs(orgs)
	if len(usable) == 0 {
		return nil, &client.CLIError{Exit: client.ExitForbidden, Code: "NO_ORG_AVAILABLE",
			Message: "本机没有可用组织的令牌，无法查询版本", Suggest: "由你执行 jiufire org list --all 查看各组织不可用的原因，用大白话告诉用户；" + askTokenHint}
	}
	borrowed := *a
	borrowed.orgID = usable[0].OrgID
	return borrowed.post(ctx, c)
}

// selfUpdate 下载 {base}/{ver}/jiufire_{ver}_{os}_{arch}.tar.gz 与 checksums.txt，校验后替换当前可执行文件。
func selfUpdate(base, version string) error {
	base = strings.TrimRight(base, "/")
	archive := fmt.Sprintf("jiufire_%s_%s_%s.tar.gz", version, runtime.GOOS, runtime.GOARCH)
	httpClient := &http.Client{Timeout: 5 * time.Minute}
	sums, err := download(httpClient, fmt.Sprintf("%s/%s/checksums.txt", base, version))
	if err != nil {
		return fmt.Errorf("下载校验文件失败：%w", err)
	}
	want := ""
	for _, line := range strings.Split(string(sums), "\n") {
		fields := strings.Fields(line)
		if len(fields) == 2 && fields[1] == archive {
			want = fields[0]
		}
	}
	if want == "" {
		return fmt.Errorf("校验文件中没有 %s", archive)
	}
	data, err := download(httpClient, fmt.Sprintf("%s/%s/%s", base, version, archive))
	if err != nil {
		return fmt.Errorf("下载安装包失败：%w", err)
	}
	sum := sha256.Sum256(data)
	if hex.EncodeToString(sum[:]) != want {
		return fmt.Errorf("安装包 SHA-256 校验失败")
	}
	binary, err := extractBinary(data)
	if err != nil {
		return err
	}
	self, err := os.Executable()
	if err != nil {
		return err
	}
	self, _ = filepath.EvalSymlinks(self)
	tmp := self + ".new"
	if err := os.WriteFile(tmp, binary, 0o755); err != nil {
		return fmt.Errorf("写入新版本失败（可能需要 sudo）：%w", err)
	}
	return os.Rename(tmp, self)
}

func download(c *http.Client, url string) ([]byte, error) {
	resp, err := c.Get(url)
	if err != nil {
		return nil, err
	}
	defer resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		return nil, fmt.Errorf("HTTP %d：%s", resp.StatusCode, url)
	}
	return io.ReadAll(io.LimitReader(resp.Body, 200<<20))
}

// extractBinary 从 tar.gz 中取出 jiufire 可执行文件。
func extractBinary(data []byte) ([]byte, error) {
	gz, err := gzip.NewReader(strings.NewReader(string(data)))
	if err != nil {
		return nil, err
	}
	defer gz.Close()
	tr := tar.NewReader(gz)
	for {
		h, err := tr.Next()
		if err == io.EOF {
			break
		}
		if err != nil {
			return nil, err
		}
		if filepath.Base(h.Name) == "jiufire" && h.Typeflag == tar.TypeReg {
			return io.ReadAll(io.LimitReader(tr, 200<<20))
		}
	}
	return nil, fmt.Errorf("安装包中没有 jiufire 可执行文件")
}

func userHome() (string, error) {
	return os.UserHomeDir()
}
