package cli

import (
	"encoding/json"
	"fmt"
	"runtime"
	"strings"

	"github.com/spf13/cobra"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/config"
	"jiufire.com/jh-cli/internal/output"
)

// versionCmd 输出 CLI 版本。
func (a *app) versionCmd() *cobra.Command {
	return &cobra.Command{
		Use:   "version",
		Short: "查看 CLI 版本",
		Args:  cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			data, _ := json.Marshal(map[string]string{"version": a.version, "os": runtime.GOOS, "arch": runtime.GOARCH})
			output.Print(&output.Envelope{OK: true, Action: "version", Data: data}, a.outputOptions())
			return nil
		},
	}
}

// configCmd 管理 ~/.jiufire/config.yaml。
func (a *app) configCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "config",
		Short: "管理本地配置（~/.jiufire/config.yaml，权限 0600）",
		Long: `管理本地配置（凭证）。
令牌按组织生成、只能在生成它的组织使用：add-token 自动识别令牌所属组织并保存；同一用户在同一组织一台电脑只能装一个，
已有有效令牌时不保存，其他组织的令牌保留不变。失效的令牌会自动从本机移除。每条业务命令用 --org-id 指定组织，自动选用该组织的令牌（见 jiufire org list）。

示例：
  jiufire config set base_url https://erp.example.com
  jiufire config add-token jf_xxx
  jiufire config remove-token <组织ID>
  jiufire config set agent_name "Claude Code"   # 只能选支持列表中的名称
  jiufire config list`,
	}
	cmd.AddCommand(
		&cobra.Command{
			Use:   "add-token <令牌>",
			Short: "保存令牌：自动识别所属组织；本机已有同组织同用户的有效令牌时不保存，其他组织的令牌保留",
			Args:  cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				return a.addToken(cmd, "config.add-token", args[0])
			},
		},
		&cobra.Command{
			Use:   "remove-token <组织ID>",
			Short: "移除本机某个组织的令牌（不影响服务端，也不影响其他组织）",
			Args:  cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				f, err := config.Load()
				if err != nil {
					return a.failLocal("config.remove-token", err)
				}
				name := config.ProfileName(a.profile, f)
				removed := false
				if p := f.Profiles[name]; p != nil {
					removed = p.RemoveToken(strings.TrimSpace(args[0]), "")
				}
				if removed {
					if err := config.Save(f); err != nil {
						return a.failLocal("config.remove-token", err)
					}
				}
				data, _ := json.Marshal(map[string]any{"profile": name, "orgId": args[0], "removed": removed})
				output.Print(&output.Envelope{OK: true, Action: "config.remove-token", Data: data}, a.outputOptions())
				return nil
			},
		},
		&cobra.Command{
			Use:   "set <key> <value>",
			Short: "设置配置项：base_url | agent_name（令牌用 add-token；set api_token 等同 add-token）",
			Args:  cobra.ExactArgs(2),
			RunE: func(cmd *cobra.Command, args []string) error {
				if args[0] == "api_token" {
					return a.addToken(cmd, "config.set", args[1])
				}
				f, err := config.Load()
				if err != nil {
					return a.failLocal("config.set", err)
				}
				name := config.ProfileName(a.profile, f)
				p := f.Profiles[name]
				if p == nil {
					p = &config.Profile{}
					f.Profiles[name] = p
				}
				if err := p.Set(args[0], args[1]); err != nil {
					return a.badArgs("config.set", err.Error())
				}
				if f.Current == "" {
					f.Current = name
				}
				if err := config.Save(f); err != nil {
					return a.failLocal("config.set", err)
				}
				data, _ := json.Marshal(map[string]string{"profile": name, "key": args[0]})
				output.Print(&output.Envelope{OK: true, Action: "config.set", Data: data}, a.outputOptions())
				return nil
			},
		},
		&cobra.Command{
			Use:   "get <key>",
			Short: "读取配置项（令牌只显示前缀）",
			Args:  cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				f, err := config.Load()
				if err != nil {
					return a.failLocal("config.get", err)
				}
				name := config.ProfileName(a.profile, f)
				p := f.Profiles[name]
				if p == nil {
					p = &config.Profile{}
				}
				value, err := p.Get(args[0])
				if err != nil {
					return a.badArgs("config.get", err.Error())
				}
				if args[0] == "api_token" {
					value = config.MaskToken(value)
				}
				data, _ := json.Marshal(map[string]string{"profile": name, "key": args[0], "value": value})
				output.Print(&output.Envelope{OK: true, Action: "config.get", Data: data}, a.outputOptions())
				return nil
			},
		},
		&cobra.Command{
			Use:   "list",
			Short: "查看生效配置及来源（参数/环境变量/文件）",
			Args:  cobra.NoArgs,
			RunE: func(cmd *cobra.Command, args []string) error {
				r, err := config.Resolve(a.profile, a.baseURL, a.orgID)
				if err != nil {
					return a.failLocal("config.list", err)
				}
				path, _ := config.Path()
				tokens := make([]map[string]string, 0, len(r.Tokens))
				for _, t := range r.Tokens {
					tokens = append(tokens, map[string]string{"orgId": t.OrgID, "orgName": t.OrgName, "tenantName": t.TenantName,
						"token": config.MaskToken(t.APIToken)})
				}
				data, _ := json.Marshal(map[string]any{
					"profile":    r.Profile,
					"configFile": path,
					"base_url":   map[string]string{"value": r.BaseURL, "source": r.Sources["base_url"]},
					"api_token":  map[string]string{"value": tokenSummary(r), "source": r.Sources["api_token"]},
					"tokens":     tokens,
					"agent_name": map[string]string{"value": r.AgentName, "source": r.Sources["agent_name"]},
				})
				output.Print(&output.Envelope{OK: true, Action: "config.list", Data: data}, a.outputOptions())
				return nil
			},
		},
		&cobra.Command{
			Use:   "use <profile>",
			Short: "切换默认配置名（多个账号或环境时使用；组织不在配置里）",
			Args:  cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				f, err := config.Load()
				if err != nil {
					return a.failLocal("config.use", err)
				}
				if f.Profiles[args[0]] == nil {
					f.Profiles[args[0]] = &config.Profile{}
				}
				f.Current = args[0]
				if err := config.Save(f); err != nil {
					return a.failLocal("config.use", err)
				}
				data, _ := json.Marshal(map[string]any{"current": f.Current, "profiles": f.ProfileNames()})
				output.Print(&output.Envelope{OK: true, Action: "config.use", Data: data}, a.outputOptions())
				return nil
			},
		},
	)
	return cmd
}

// addToken 向服务端确认令牌所属组织后保存：同一组织替换旧令牌，其他组织的令牌保留。
func (a *app) addToken(cmd *cobra.Command, action, token string) error {
	token = strings.TrimSpace(token)
	if !strings.HasPrefix(token, "jf_") {
		return a.badArgs(action, "令牌格式不对（应以 jf_ 开头）：请用户在久火网页右上角头像菜单「我的令牌」重新复制")
	}
	cfg, err := config.Resolve(a.profile, a.baseURL, "")
	if err != nil {
		return a.failLocal(action, err)
	}
	orgs, res, cerr := a.probeToken(cmd.Context(), cfg, token)
	if cerr != nil {
		return a.failLocal(action, cerr)
	}
	if !res.Success {
		return a.invokeResult(cmd, action, res)
	}
	if len(orgs) == 0 {
		return a.failLocal(action, &client.CLIError{Exit: client.ExitForbidden, Code: "ORG_NOT_FOUND",
			Message: "没查到这个令牌所属的组织，未保存", Suggest: askTokenHint})
	}
	if err := a.migrateLegacy(cmd.Context(), cfg); err != nil {
		return a.failLocal(action, err)
	}
	if err := a.ensureNotInstalled(cmd.Context(), cfg, token, orgs[0]); err != nil {
		return a.failLocal(action, err)
	}
	replaced, err := a.saveOrgTokens(cfg.Profile, token, orgs)
	if err != nil {
		return a.failLocal(action, err)
	}
	f, _ := config.Load()
	total := 0
	if f != nil && f.Profiles[cfg.Profile] != nil {
		total = len(f.Profiles[cfg.Profile].Tokens)
	}
	items := make([]map[string]any, 0, len(orgs))
	names := make([]string, 0, len(orgs))
	for _, o := range orgs {
		items = append(items, map[string]any{"orgId": o.OrgID, "orgName": o.OrgName, "tenantName": o.TenantName,
			"status": o.Status, "reason": orgStatusText(o)})
		names = append(names, o.OrgName)
	}
	data, _ := json.Marshal(map[string]any{"profile": cfg.Profile, "orgs": items, "replaced": replaced > 0, "totalOrgs": total})
	hint := fmt.Sprintf("已保存「%s」的令牌，本机共有 %d 个组织的令牌（其他组织的令牌保留不变）。用这个组织时业务命令加 --org-id %s",
		strings.Join(names, "、"), total, orgs[0].OrgID)
	if !orgs[0].Authorized {
		hint += "；但该组织目前不可用：" + orgStatusText(orgs[0]) + "，用大白话告诉用户"
	}
	output.Print(&output.Envelope{OK: true, Action: action, Data: data, Hints: []string{hint}}, a.outputOptions())
	return nil
}
