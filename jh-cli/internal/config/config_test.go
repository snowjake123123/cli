package config

import "testing"

func TestSetAgentNameRejectsUnsupported(t *testing.T) {
	p := &Profile{}
	if err := p.Set("agent_name", "邮件工作助理"); err == nil {
		t.Fatal("不在支持列表中的名称应报错")
	}
	if err := p.Set("agent_name", "claude code"); err != nil || p.AgentName != "Claude Code" {
		t.Fatalf("应规整为支持的名称：%q, %v", p.AgentName, err)
	}
	if err := p.Set("agent_name", "AccioWork"); err != nil || p.AgentName != "AccioWork" {
		t.Fatalf("AccioWork 应支持：%q, %v", p.AgentName, err)
	}
}

// 组织只来自本条命令的 --org-id：旧环境变量与配置文件里的 org_id 被忽略，但文件原样保留，便于降级回 0.3.x。
func TestOrgOnlyFromFlagAndLegacyKept(t *testing.T) {
	t.Setenv(EnvHome, t.TempDir())
	t.Setenv(EnvProfile, "")
	t.Setenv(EnvLegacyOrgID, "222")
	f := &File{Current: "default", Profiles: map[string]*Profile{
		"default": {BaseURL: "https://erp.example.com", LegacyOrgID: "111", APIToken: "jf_x"}}}
	if err := Save(f); err != nil {
		t.Fatal(err)
	}
	r, err := Resolve("", "", "")
	if err != nil {
		t.Fatal(err)
	}
	if r.OrgID != "" || r.Sources["org_id"] != "unset" {
		t.Fatalf("未传 --org-id 时不应有组织：%q（%s）", r.OrgID, r.Sources["org_id"])
	}
	if len(r.IgnoredOrg) != 2 {
		t.Fatalf("应提示忽略环境变量与配置文件两处：%v", r.IgnoredOrg)
	}
	r, _ = Resolve("", "", "333")
	if r.OrgID != "333" || r.Sources["org_id"] != "flag" {
		t.Fatalf("--org-id 应生效：%q", r.OrgID)
	}
	// 改其他配置项再保存：旧 org_id 不丢
	loaded, _ := Load()
	if err := loaded.Profiles["default"].Set("agent_name", "Codex"); err != nil {
		t.Fatal(err)
	}
	if err := Save(loaded); err != nil {
		t.Fatal(err)
	}
	again, _ := Load()
	if again.Profiles["default"].LegacyOrgID != "111" {
		t.Fatalf("旧 org_id 应原样保留：%q", again.Profiles["default"].LegacyOrgID)
	}
}

func TestOrgIsNotAConfigKey(t *testing.T) {
	p := &Profile{}
	if err := p.Set("org_id", "1"); err == nil {
		t.Fatal("org_id 不应再能设置")
	}
	if _, err := p.Get("org_id"); err == nil {
		t.Fatal("org_id 不应再能读取")
	}
}
