package skill

import (
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestNamesBaseFirst(t *testing.T) {
	names := Names()
	if len(names) < 2 || names[0] != BaseSkill {
		t.Fatalf("基础技能应排第一且至少有一个场景技能，实际：%v", names)
	}
	for _, n := range names {
		if _, err := assets.ReadFile("assets/" + n + "/SKILL.md"); err != nil {
			t.Errorf("技能 %s 缺少 SKILL.md", n)
		}
	}
}

func TestTextIncludesSkillAndReferences(t *testing.T) {
	text, err := Text(BaseSkill)
	if err != nil {
		t.Fatal(err)
	}
	if !strings.HasPrefix(text, "---\nname: jiufire-erp") {
		t.Fatalf("应以 SKILL.md 开头，实际开头：%q", text[:40])
	}
	for _, ref := range []string{"glossary.md", "safety.md", "troubleshooting.md"} {
		if !strings.Contains(text, "<!-- jiufire-erp/references/"+ref+" -->") {
			t.Errorf("缺少参考文档 %s", ref)
		}
	}
}

func TestTextAllAndUnknown(t *testing.T) {
	all, err := Text("")
	if err != nil {
		t.Fatal(err)
	}
	if !strings.HasPrefix(all, "---\nname: jiufire-erp") {
		t.Fatal("全文应以基础技能开头")
	}
	for _, n := range Names() {
		if !strings.Contains(all, "name: "+n+"\n") {
			t.Errorf("全文缺少技能 %s", n)
		}
	}
	if !strings.Contains(all, "<!-- jiufire-customer-research/references/contact-roles.md -->") {
		t.Error("全文缺少客户背调的参考文档")
	}
	if _, err := Text("nope"); err == nil {
		t.Error("未知技能名应报错")
	}
}

func TestSkillFrontMatterNameMatchesDir(t *testing.T) {
	for _, n := range Names() {
		data, _ := assets.ReadFile("assets/" + n + "/SKILL.md")
		if !strings.HasPrefix(string(data), "---\nname: "+n+"\ndescription: ") {
			t.Errorf("技能 %s 的 front matter name 与目录名不一致", n)
		}
	}
}

func TestResolveRootCompat(t *testing.T) {
	root := filepath.Join("x", "skills")
	if got := ResolveRoot(filepath.Join(root, BaseSkill)); got != root {
		t.Errorf("旧写法应解析为上级目录，实际 %s", got)
	}
	if got := ResolveRoot(root); got != root {
		t.Errorf("根目录应原样返回，实际 %s", got)
	}
}

func TestInstallAll(t *testing.T) {
	root := t.TempDir()
	keep := filepath.Join(root, BaseSkill, "mine.md")
	if err := os.MkdirAll(filepath.Dir(keep), 0o755); err != nil {
		t.Fatal(err)
	}
	if err := os.WriteFile(keep, []byte("x"), 0o644); err != nil {
		t.Fatal(err)
	}
	results := InstallAll("test", root)
	if len(results) != len(Names()) {
		t.Fatalf("每个技能一条结果，实际 %d", len(results))
	}
	for _, r := range results {
		if r.Error != "" {
			t.Fatalf("%s 安装失败：%s", r.Skill, r.Error)
		}
		if _, err := os.Stat(filepath.Join(root, r.Skill, "SKILL.md")); err != nil {
			t.Errorf("%s 未写入 SKILL.md", r.Skill)
		}
	}
	if _, err := os.Stat(filepath.Join(root, "jiufire-customer-research", "references", "report-template.md")); err != nil {
		t.Error("客户背调参考文档未写入")
	}
	if _, err := os.Stat(keep); err != nil {
		t.Error("用户自己的文件不应被删除")
	}
}
