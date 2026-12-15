package cli

import (
	"context"
	"encoding/json"
	"fmt"
	"strconv"
	"strings"

	"github.com/spf13/cobra"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/output"
)

// orgItem 是 /meta/orgs 返回的组织。
type orgItem struct {
	OrgID      string `json:"orgId"`
	UserID     string `json:"userId,omitempty"` // 令牌所属的组织用户（旧版服务端不返回）
	OrgName    string `json:"orgName"`
	TenantName string `json:"tenantName"`
	DefaultOrg bool   `json:"defaultOrg"`
	Authorized bool   `json:"authorized"`
	// Status：AVAILABLE 可用；USER_DISABLED 用户在该组织已被禁用；ORG_DISABLED 组织或租户已停用；NOT_AUTHORIZED 未授权 AI Agent 服务
	Status  string `json:"status,omitempty"`
	Message string `json:"message,omitempty"`
}

// orgStatusText 把组织状态翻译为给用户看的原因。
func orgStatusText(o orgItem) string {
	switch o.Status {
	case "USER_DISABLED":
		return "你在该组织的用户已被禁用"
	case "ORG_DISABLED":
		return "该组织或所在租户已停用"
	case "NOT_AUTHORIZED":
		return "未被授权使用 AI Agent 服务"
	case orgStatusTokenInvalid:
		return "该组织的令牌已失效（已销毁、过期或改过密码），已从本机移除"
	}
	if o.Authorized {
		return "可用"
	}
	return "不可用"
}

// orgCmd：令牌按组织生成，本机可保存多个组织的令牌；组织不保存为“当前组织”，每条业务命令用 --org-id 指定。
func (a *app) orgCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "org",
		Short: "组织：列出本机已有令牌的组织（令牌按组织生成，每条业务命令用 --org-id 指定组织）",
	}
	var showAll bool
	listCmd := &cobra.Command{
		Use:   "list",
		Short: "列出本机已有令牌、且可用的组织；--all 同时列出不可用组织及原因",
		Long: `列出本机已保存令牌的组织（逐个向服务端确认可用状态）。对话开头执行一次，把用户说的组织名（简称即可）
对应到 orgId，之后这个对话的每条业务命令都加 --org-id <orgId>；只有一个可用组织时直接使用，不必询问用户。

令牌按组织生成，只能在生成它的组织使用。用户要用的组织不在列表里，就请用户在那个组织的
久火网页右上角「我的令牌」生成令牌发给你，由你执行 jiufire config add-token <令牌> 保存。
用户问“为什么在某组织不能用”时加 --all：status 为 USER_DISABLED（用户已被禁用）、
NOT_AUTHORIZED（未授权 AI Agent 服务，message 说明哪一级未授权）、ORG_DISABLED（组织或租户已停用）
或 TOKEN_INVALID（该组织令牌已失效，已从本机移除）。`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			orgs, res, cerr := a.listOrgs(cmd.Context())
			if cerr != nil {
				return a.failLocal("org.list", cerr)
			}
			if !res.Success {
				return a.invokeResult(cmd, "org.list", res)
			}
			items := make([]map[string]any, 0, len(orgs))
			var usable []orgItem
			for _, o := range orgs {
				if o.Authorized {
					usable = append(usable, o)
				} else if !showAll {
					continue
				}
				item := map[string]any{"orgId": o.OrgID, "orgName": o.OrgName, "tenantName": o.TenantName}
				if showAll {
					item["status"] = o.Status
					item["reason"] = orgStatusText(o)
					if o.Message != "" {
						item["message"] = o.Message
					}
				}
				items = append(items, item)
			}
			data, _ := json.Marshal(items)
			env := &output.Envelope{OK: true, Action: "org.list", Data: data, TraceID: res.TraceID}
			switch len(usable) {
			case 0:
				env.Hints = []string{"本机没有可用组织的令牌：由你执行 jiufire org list --all 查看原因（被禁用 / 未授权 / 已停用 / 令牌失效），用大白话告诉用户；" + askTokenHint}
			case 1:
				env.Hints = []string{fmt.Sprintf("本机只有「%s」一个可用组织：本对话的业务命令都加 --org-id %s，不必询问用户；"+
					"用户要用其他组织时，%s", usable[0].OrgName, usable[0].OrgID, askTokenHint)}
			default:
				env.Hints = []string{fmt.Sprintf("本机有 %d 个可用组织的令牌：按用户说的组织名对应 orgId（说不清时把列表给用户选），"+
					"之后本对话的每条业务命令都加 --org-id <orgId>；用户要用的组织不在列表里时，%s", len(usable), askTokenHint)}
			}
			output.Print(env, a.outputOptions())
			return nil
		},
	}
	listCmd.Flags().BoolVar(&showAll, "all", false, "同时列出不可用组织及原因（用户已禁用 / 未授权 / 组织停用 / 令牌失效）")
	cmd.AddCommand(listCmd, &cobra.Command{
		Use:    "use",
		Short:  "已移除：组织不再保存在本地，每条业务命令用 --org-id 指定",
		Hidden: true,
		RunE: func(cmd *cobra.Command, args []string) error {
			return a.failLocal("org.use", &client.CLIError{Exit: client.ExitBadArgs, Code: "ORG_USE_REMOVED",
				Message: "久火命令行工具 0.4.0 起不再切换、保存组织（避免同一台电脑上多个工作空间互相覆盖），本次没有任何改动",
				Suggest: "之后本对话的每条业务命令都由你加上 --org-id <组织ID>（本机已有令牌的组织由你执行 jiufire org list 查看）；" + skillOutdatedHint})
		},
	})
	return cmd
}

// usableOrgs 只保留可用组织。
func usableOrgs(orgs []orgItem) []orgItem {
	var usable []orgItem
	for _, o := range orgs {
		if o.Authorized {
			usable = append(usable, o)
		}
	}
	return usable
}

// orgRequired 是业务命令未带 --org-id 时的错误：列出可用组织，不读取、不写入任何数据，也不替用户选。
func (a *app) orgRequired(ctx context.Context) error {
	orgs, res, err := a.listOrgs(ctx)
	if err != nil {
		return err
	}
	if !res.Success {
		exit := client.ExitCodeFor(res.Code, res.HTTPStatus)
		msg := res.Msg
		if msg == "" {
			msg = fmt.Sprintf("HTTP %d", res.HTTPStatus)
		}
		return &client.CLIError{Exit: exit, Code: strconv.Itoa(res.Code), Message: "未指定组织，查询可用组织失败：" + msg,
			Suggest: client.SuggestForCode(res.Code, exit)}
	}
	usable := usableOrgs(orgs)
	switch len(usable) {
	case 0:
		return &client.CLIError{Exit: client.ExitForbidden, Code: "NO_ORG_AVAILABLE",
			Message: "本机没有可用组织的令牌（需在该组织的用户已启用、已被授权使用 AI Agent 服务，且令牌有效）",
			Suggest: "由你执行 jiufire org list --all 查看各组织不可用的原因，用大白话如实告诉用户；" + askTokenHint}
	case 1:
		return &client.CLIError{Exit: client.ExitBadArgs, Code: "ORG_REQUIRED",
			Message: fmt.Sprintf("未指定组织。本机只有一个可用组织的令牌：%s", orgLabel(usable[0])),
			Suggest: fmt.Sprintf("不必询问用户：由你在原命令加 --org-id %s 重跑，本对话之后的业务命令也都带上。", usable[0].OrgID) + skillOutdatedHint}
	}
	names := make([]string, 0, len(usable))
	for _, o := range usable {
		names = append(names, orgLabel(o))
	}
	return &client.CLIError{Exit: client.ExitBadArgs, Code: "ORG_REQUIRED",
		Message: fmt.Sprintf("未指定组织。本机有 %d 个可用组织的令牌：%s", len(usable), strings.Join(names, "；")),
		Suggest: "用户已说明组织（简称即可）就对应到上面的组织 ID；否则用大白话把组织名称列给用户，问这次用哪个。之后本对话的每条业务命令都由你加 --org-id <组织ID>，不要猜。" + skillOutdatedHint}
}

// skillOutdatedHint 提示更新技能：从 0.3.x 升级后，已安装的技能可能还写着 org use / 默认沿用组织。
const skillOutdatedHint = "如果你的技能说明里还写着 org use 或“默认沿用组织”，说明久火技能是旧版：用大白话问用户是否更新久火技能，同意后由你执行 jiufire skill install" +
	"（技能不在 Claude Code / Codex 默认目录的加 --dir <你的技能目录>；不支持技能目录的助手执行 jiufire skill show 重新阅读）"

func orgLabel(o orgItem) string {
	return fmt.Sprintf("%s（%s，ID %s）", o.OrgName, o.TenantName, o.OrgID)
}
