// Package skill 内嵌 AI 助手技能（每个技能一个目录：SKILL.md 与参考文档），由 jiufire skill install 释放到各 Agent 目录。
package skill

import (
	"embed"
	"fmt"
	"io/fs"
	"os"
	"path"
	"path/filepath"
	"sort"
	"strings"
)

// BaseSkill 是基础技能（命令与安全规则），场景技能都依赖它，安装和展示时排在最前。
const BaseSkill = "jiufire-erp"

//go:embed assets
var assets embed.FS

// Target 是一个安装目标：某个 Agent 的技能根目录。
type Target struct {
	Agent string `json:"agent"`
	Root  string `json:"root"`
}

// Result 是一个技能的安装结果。
type Result struct {
	Agent   string   `json:"agent"`
	Skill   string   `json:"skill,omitempty"`
	Dir     string   `json:"dir"`
	Files   []string `json:"files,omitempty"`
	Skipped string   `json:"skipped,omitempty"`
	Error   string   `json:"error,omitempty"`
}

// Names 返回内嵌的全部技能名，基础技能在前，其余按名称排序。
func Names() []string {
	entries, _ := assets.ReadDir("assets")
	var names []string
	for _, e := range entries {
		if e.IsDir() && e.Name() != BaseSkill {
			names = append(names, e.Name())
		}
	}
	sort.Strings(names)
	return append([]string{BaseSkill}, names...)
}

func known(name string) bool {
	for _, n := range Names() {
		if n == name {
			return true
		}
	}
	return false
}

// KnownTargets 返回已知 Agent 的技能根目录；detected 表示本机已安装该 Agent（目录存在）。
func KnownTargets() (map[string]Target, map[string]bool) {
	home, _ := os.UserHomeDir()
	targets := map[string]Target{
		"claude": {Agent: "Claude Code", Root: filepath.Join(home, ".claude", "skills")},
		"codex":  {Agent: "Codex", Root: filepath.Join(home, ".codex", "skills")},
	}
	detected := map[string]bool{
		"claude": exists(filepath.Join(home, ".claude")),
		"codex":  exists(filepath.Join(home, ".codex")),
	}
	return targets, detected
}

// ResolveRoot 把用户给的目录解析为技能根目录：兼容旧写法 `<技能目录>/jiufire-erp`（末级是技能名时取上级）。
func ResolveRoot(dir string) string {
	if known(filepath.Base(dir)) {
		return filepath.Dir(dir)
	}
	return dir
}

// InstallAll 把全部技能写入 root/<技能名>，每个技能一条结果。
func InstallAll(agent, root string) []Result {
	var results []Result
	for _, name := range Names() {
		results = append(results, install(agent, name, filepath.Join(root, name)))
	}
	return results
}

// install 把一个内嵌技能写入目录（覆盖同名文件，保留用户新增的其他文件）。
func install(agent, name, dir string) Result {
	result := Result{Agent: agent, Skill: name, Dir: dir}
	src := path.Join("assets", name)
	err := fs.WalkDir(assets, src, func(p string, d fs.DirEntry, walkErr error) error {
		if walkErr != nil {
			return walkErr
		}
		rel, err := filepath.Rel(src, p)
		if err != nil {
			return err
		}
		target := filepath.Join(dir, rel)
		if d.IsDir() {
			return os.MkdirAll(target, 0o755)
		}
		data, err := assets.ReadFile(p)
		if err != nil {
			return err
		}
		if err := os.WriteFile(target, data, 0o644); err != nil {
			return err
		}
		result.Files = append(result.Files, rel)
		return nil
	})
	if err != nil {
		result.Error = err.Error()
	}
	return result
}

// Text 返回技能全文（SKILL.md 在前，references/ 按文件名排序附后），供不支持技能目录的助手直接阅读。
// name 为空时按 Names() 顺序输出全部技能。
func Text(name string) (string, error) {
	if name != "" {
		if !known(name) {
			return "", fmt.Errorf("没有名为 %s 的技能，可用：%s", name, strings.Join(Names(), "、"))
		}
		return text(name)
	}
	var parts []string
	for _, n := range Names() {
		t, err := text(n)
		if err != nil {
			return "", err
		}
		parts = append(parts, t)
	}
	return strings.Join(parts, "\n\n===\n\n"), nil
}

func text(name string) (string, error) {
	main, err := assets.ReadFile(path.Join("assets", name, "SKILL.md"))
	if err != nil {
		return "", err
	}
	var b strings.Builder
	b.Write(main)
	refs, err := fs.Glob(assets, path.Join("assets", name, "references", "*.md"))
	if err != nil {
		return "", err
	}
	sort.Strings(refs)
	for _, ref := range refs {
		data, err := assets.ReadFile(ref)
		if err != nil {
			return "", err
		}
		b.WriteString("\n\n---\n\n<!-- " + name + "/references/" + path.Base(ref) + " -->\n\n")
		b.Write(data)
	}
	return b.String(), nil
}

func exists(path string) bool {
	_, err := os.Stat(path)
	return err == nil
}
