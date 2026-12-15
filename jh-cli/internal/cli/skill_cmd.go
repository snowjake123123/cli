package cli

import (
	"encoding/json"
	"fmt"
	"strings"

	"github.com/spf13/cobra"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/output"
	"jiufire.com/jh-cli/internal/skill"
)

// skillCmd 安装 AI 助手技能。
func (a *app) skillCmd() *cobra.Command {
	cmd := &cobra.Command{
		Use:   "skill",
		Short: "安装或查看久火 ERP 技能（Claude Code、Codex 等 AI 助手的使用规则）",
	}
	var agent, dir string
	install := &cobra.Command{
		Use:   "install",
		Short: "把全部技能写入 AI 助手的技能目录（默认自动识别本机已安装的助手）",
		Long:  "把内嵌的全部技能（基础技能 jiufire-erp 与各场景技能）分别写入 <技能根目录>/<技能名>。",
		Example: `  jiufire skill install
  jiufire skill install --agent claude
  jiufire skill install --dir ~/workbuddy/skills   # 其他助手手动指定技能根目录`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			var results []skill.Result
			if dir != "" {
				results = append(results, skill.InstallAll("custom", skill.ResolveRoot(expandHome(dir)))...)
			} else {
				targets, detected := skill.KnownTargets()
				for _, key := range []string{"claude", "codex"} {
					t := targets[key]
					switch {
					case agent != "all" && agent != "" && agent != key:
						continue
					case agent == "" && !detected[key]:
						results = append(results, skill.Result{Agent: t.Agent, Dir: t.Root, Skipped: "本机未检测到该助手，如需安装请加 --agent " + key})
					default:
						results = append(results, skill.InstallAll(t.Agent, t.Root)...)
					}
				}
			}
			ok := true
			for _, r := range results {
				if r.Error != "" {
					ok = false
				}
			}
			data, _ := json.Marshal(map[string]any{"results": results,
				"manual": "WorkBuddy、Cursor 等其他助手：用 --dir 指定其技能目录，或把技能目录内容复制过去"})
			output.Print(&output.Envelope{OK: ok, Action: "skill.install", Data: data}, a.outputOptions())
			if !ok {
				return &exitError{code: client.ExitGeneral}
			}
			return nil
		},
	}
	install.Flags().StringVar(&agent, "agent", "", "claude | codex | all（默认自动识别）")
	install.Flags().StringVar(&dir, "dir", "", "安装到指定的技能根目录（兼容旧写法 <技能目录>/jiufire-erp）")
	var name string
	show := &cobra.Command{
		Use:   "show",
		Short: "输出完整技能文本（Markdown），供不支持技能目录的助手阅读并记住",
		Long:  "输出技能文本（SKILL.md 与 references），默认输出全部技能，--name 只输出一个。这是唯一不输出 JSON 信封的命令，stdout 为 Markdown 原文。",
		Example: `  jiufire skill show
  jiufire skill show --name jiufire-customer-research`,
		Args: cobra.NoArgs,
		RunE: func(cmd *cobra.Command, args []string) error {
			text, err := skill.Text(name)
			if err != nil {
				return a.failLocal("skill.show", err)
			}
			fmt.Fprintln(cmd.OutOrStdout(), text)
			return nil
		},
	}
	show.Flags().StringVar(&name, "name", "", "只输出指定技能："+strings.Join(skill.Names(), " | "))
	cmd.AddCommand(install, show)
	return cmd
}

func expandHome(path string) string {
	if strings.HasPrefix(path, "~/") {
		if home, err := userHome(); err == nil {
			return home + path[1:]
		}
	}
	return path
}
