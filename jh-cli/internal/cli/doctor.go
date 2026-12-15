package cli

import (
	"encoding/json"
	"fmt"
	"strconv"
	"strings"

	"github.com/spf13/cobra"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/config"
	"jiufire.com/jh-cli/internal/output"
)

// check 是一项自检结果。
type check struct {
	Name   string `json:"name"`
	OK     bool   `json:"ok"`
	Detail string `json:"detail"`
}

// doctorCmd 自检：配置、连通与可用组织、（指定组织时）身份与可用命令、版本。不指定组织也能运行。
func (a *app) doctorCmd() *cobra.Command {
	return &cobra.Command{
		Use:   "doctor",
		Short: "自检配置、连通性、可用组织与版本（遇到问题先运行它；加 --org-id 同时检查该组织的身份与权限）",
		Args:  cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			var checks []check
			exit := client.ExitOK
			fail := func(c check, code int) {
				checks = append(checks, c)
				if exit == client.ExitOK {
					exit = code
				}
			}
			r, err := config.Resolve(a.profile, a.baseURL, a.orgID)
			if err != nil {
				fail(check{Name: "配置", Detail: err.Error()}, client.ExitBadArgs)
				return a.printDoctor(checks, exit)
			}
			detail := fmt.Sprintf("profile=%s base_url=%s(%s) 令牌=%s", r.Profile, r.BaseURL, r.Sources["base_url"], tokenSummary(r))
			if len(r.IgnoredOrg) > 0 {
				detail += "；已忽略旧版组织设置（" + strings.Join(r.IgnoredOrg, "、") + "），组织改为每条命令用 --org-id 指定"
			}
			checks = append(checks, check{Name: "配置", OK: r.BaseURL != "" && (r.APIToken != "" || len(r.Tokens) > 0), Detail: detail})

			// 本机各组织令牌：同时验证连通与令牌
			orgs, res, cerr := a.listOrgs(cmd.Context())
			if cerr != nil || !res.Success {
				msg, code := failureOf(cerr, res)
				fail(check{Name: "连通与令牌", Detail: msg}, code)
				return a.printDoctor(checks, exit)
			}
			usable := usableOrgs(orgs)
			names := make([]string, 0, len(usable))
			for _, o := range usable {
				names = append(names, orgLabel(o))
			}
			if len(usable) == 0 {
				fail(check{Name: "可用组织", Detail: "本机没有可用组织的令牌：由你执行 jiufire org list --all 查看原因，用大白话告诉用户；" + askTokenHint}, client.ExitForbidden)
			} else {
				checks = append(checks, check{Name: "可用组织", OK: true,
					Detail: fmt.Sprintf("%d 个：%s；业务命令都要加 --org-id <组织ID>，自动选用该组织的令牌", len(usable), strings.Join(names, "；"))})
			}

			if a.orgID != "" {
				a.checkOrg(cmd, &checks, fail)
			}

			ver, cerr := a.versionInfo(cmd.Context())
			if cerr == nil && ver.Success {
				var v map[string]string
				_ = json.Unmarshal(ver.Data, &v)
				detail := "当前 " + a.version
				ok := true
				if v["minSupportedVersion"] != "" && versionLess(a.version, v["minSupportedVersion"]) {
					ok = false
					detail += "，低于最低支持版本 " + v["minSupportedVersion"] + "：问用户是否升级，同意后由你执行 jiufire upgrade"
				} else if v["latestVersion"] != "" && versionLess(a.version, v["latestVersion"]) {
					detail += "，有新版本 " + v["latestVersion"] + "（可问用户是否升级，同意后由你执行 jiufire upgrade）"
				} else {
					detail += "（最新）"
				}
				if ok {
					checks = append(checks, check{Name: "CLI 版本", OK: true, Detail: detail})
				} else {
					fail(check{Name: "CLI 版本", Detail: detail}, client.ExitUpgrade)
				}
			}
			return a.printDoctor(checks, exit)
		},
	}
}

// checkOrg 检查 --org-id 指定组织下的身份与可用命令。
func (a *app) checkOrg(cmd *cobra.Command, checks *[]check, fail func(check, int)) {
	whoami, cerr := a.post(cmd.Context(), call{action: "meta.whoami", path: "meta/whoami"})
	if cerr != nil || !whoami.Success {
		msg, code := failureOf(cerr, whoami)
		fail(check{Name: "组织身份", Detail: msg}, code)
		return
	}
	var me map[string]string
	_ = json.Unmarshal(whoami.Data, &me)
	expire := me["tokenExpireTime"]
	if expire == "" {
		expire = "永不过期"
	}
	*checks = append(*checks, check{Name: "组织身份", OK: true,
		Detail: fmt.Sprintf("用户 %s / 组织 %s / 租户 %s；令牌 %s 到期 %s", me["userName"], me["orgName"], me["tenantName"], me["tokenPrefix"], expire)})

	caps, cerr := a.post(cmd.Context(), call{action: "meta.capabilities", path: "meta/capabilities"})
	if cerr != nil || !caps.Success {
		fail(check{Name: "可用能力", Detail: "获取失败"}, client.ExitGeneral)
		return
	}
	var items []struct {
		Group string `json:"group"`
	}
	_ = json.Unmarshal(caps.Data, &items)
	groups := map[string]bool{}
	var names []string
	for _, it := range items {
		if !groups[it.Group] {
			groups[it.Group] = true
			names = append(names, it.Group)
		}
	}
	*checks = append(*checks, check{Name: "可用能力", OK: len(names) > 0, Detail: strings.Join(names, ", ")})
}

// tokenSummary 概括本机令牌（只显示前缀）。
func tokenSummary(r *config.Resolved) string {
	if r.Sources["api_token"] == "env" {
		return config.MaskToken(r.APIToken) + "(环境变量)"
	}
	if len(r.Tokens) == 0 {
		if r.APIToken != "" {
			return config.MaskToken(r.APIToken) + "(旧版单个令牌，首次使用时按所属组织迁移)"
		}
		return "未配置"
	}
	parts := make([]string, 0, len(r.Tokens))
	for _, t := range r.Tokens {
		parts = append(parts, fmt.Sprintf("%s(ID %s)=%s", t.OrgName, t.OrgID, config.MaskToken(t.APIToken)))
	}
	return fmt.Sprintf("%d 个组织：%s", len(r.Tokens), strings.Join(parts, "；"))
}

// failureOf 把本地错误或服务端失败转为一行说明与退出码。
func failureOf(cerr error, res *client.Result) (string, int) {
	if cerr != nil {
		if ce, ok := cerr.(*client.CLIError); ok {
			return ce.Message + "；" + ce.Suggest, ce.Exit
		}
		return cerr.Error(), client.ExitUnavailable
	}
	code := client.ExitCodeFor(res.Code, res.HTTPStatus)
	return fmt.Sprintf("%s（%d）；%s", res.Msg, res.Code, client.SuggestForCode(res.Code, code)), code
}

func (a *app) printDoctor(checks []check, exit int) error {
	data, _ := json.Marshal(map[string]any{"checks": checks})
	env := &output.Envelope{OK: exit == client.ExitOK, Action: "doctor", Data: data}
	output.Print(env, a.outputOptions())
	if exit != client.ExitOK {
		return &exitError{code: exit}
	}
	return nil
}

// versionLess 比较 主.次.修订（忽略 v 前缀与预发布后缀）；无法解析时返回 false。
func versionLess(current, target string) bool {
	c, okC := parseVersion(current)
	t, okT := parseVersion(target)
	if !okC || !okT {
		return false
	}
	for i := 0; i < 3; i++ {
		if c[i] != t[i] {
			return c[i] < t[i]
		}
	}
	return false
}

func parseVersion(v string) ([3]int, bool) {
	var out [3]int
	v = strings.TrimPrefix(strings.TrimSpace(v), "v")
	if i := strings.IndexAny(v, "-+"); i >= 0 {
		v = v[:i]
	}
	parts := strings.Split(v, ".")
	if len(parts) == 0 || parts[0] == "" {
		return out, false
	}
	for i := 0; i < 3 && i < len(parts); i++ {
		n, err := strconv.Atoi(parts[i])
		if err != nil {
			return out, false
		}
		out[i] = n
	}
	return out, true
}
