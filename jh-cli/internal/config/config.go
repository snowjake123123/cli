// Package config 负责读取与保存 CLI 配置（凭证）：命令行参数 > 环境变量 > 配置文件。
//
// 令牌按组织生成、只能在生成它的组织使用：同一配置下可保存多个组织的令牌（tokens），
// 每条业务命令用 --org-id 指定组织，CLI 按组织选用对应令牌；不保存“当前组织”，避免多个工作空间互相覆盖。
package config

import (
	"errors"
	"fmt"
	"os"
	"path/filepath"
	"sort"
	"strings"

	"gopkg.in/yaml.v3"
)

// 环境变量名。
const (
	EnvHome    = "JIUFIRE_HOME"
	EnvProfile = "JIUFIRE_PROFILE"
	EnvBaseURL = "JIUFIRE_BASE_URL"
	// EnvLegacyOrgID 是 0.3.x 及以前读取的组织环境变量；0.4.0 起不再读取，只用于提示已忽略。
	EnvLegacyOrgID = "JIUFIRE_ORG_ID"
	EnvAPIToken    = "JIUFIRE_API_TOKEN"
	EnvAgentName   = "JIUFIRE_AGENT_NAME"
	EnvInsecure    = "JIUFIRE_INSECURE"
)

// DefaultProfile 是默认配置名。
const DefaultProfile = "default"

// Keys 是 config set/get 支持的配置项。
var Keys = []string{"base_url", "api_token", "agent_name"}

// errOrgNotConfig 说明组织不再是配置项。
var errOrgNotConfig = errors.New("组织不保存在配置里：由你在每条业务命令加 --org-id <组织ID>（本机已有令牌的组织由你执行 jiufire org list 查看）")

// AgentOther 是不在支持列表中的助手统一使用的名称。
const AgentOther = "Other"

// SupportedAgents 是 agent_name 的可选值，与 ERP「令牌管理 → 操作记录」的 Agent 筛选一致；不在列表中的助手用 Other。
var SupportedAgents = []string{"Claude Code", "Codex", "WorkBuddy", "AccioWork", "Zcode", "Qoder", "Kimi", "MiniMax", "千问", "豆包", AgentOther}

// agentAliases 是常见别名（键为 agentKey 规整后的值）。
var agentAliases = map[string]string{"qwen": "千问", "通义千问": "千问", "doubao": "豆包"}

// NormalizeAgentName 把输入匹配为支持的 Agent 名称（忽略大小写、空格、连字符、下划线），不支持时返回 false。
func NormalizeAgentName(value string) (string, bool) {
	key := agentKey(value)
	if key == "" {
		return "", false
	}
	for _, name := range SupportedAgents {
		if agentKey(name) == key {
			return name, true
		}
	}
	name, ok := agentAliases[key]
	return name, ok
}

func agentKey(value string) string {
	return strings.NewReplacer(" ", "", "-", "", "_", "").Replace(strings.ToLower(strings.TrimSpace(value)))
}

// OrgToken 是某个组织的令牌：令牌只能在该组织使用。
type OrgToken struct {
	OrgID      string `yaml:"org_id"`
	OrgName    string `yaml:"org_name,omitempty"`
	TenantName string `yaml:"tenant_name,omitempty"`
	APIToken   string `yaml:"api_token"`
}

// Profile 是一组凭证（区分不同账号或环境）。
type Profile struct {
	BaseURL string `yaml:"base_url,omitempty"`
	// LegacyOrgID 是 0.3.x 及以前写入的组织：0.4.0 起不读取，但原样保留，降级回旧版时仍可用。
	LegacyOrgID string `yaml:"org_id,omitempty"`
	// APIToken 是 0.4.0 以前的单个令牌：首次使用时按服务端绑定的组织迁入 Tokens，原值保留便于降级。
	APIToken  string     `yaml:"api_token,omitempty"`
	Tokens    []OrgToken `yaml:"tokens,omitempty"`
	AgentName string     `yaml:"agent_name,omitempty"`
}

// TokenFor 返回某组织的令牌，没有时返回 nil。
func (p *Profile) TokenFor(orgID string) *OrgToken {
	for i := range p.Tokens {
		if p.Tokens[i].OrgID == orgID {
			return &p.Tokens[i]
		}
	}
	return nil
}

// HasToken 判断某个令牌是否已按组织保存。
func (r *Resolved) HasToken(token string) bool {
	for _, t := range r.Tokens {
		if t.APIToken == token {
			return true
		}
	}
	return false
}

// PutToken 保存组织令牌：同一组织只保留一个，其他组织不受影响；返回是否替换了旧令牌。
func (p *Profile) PutToken(t OrgToken) bool {
	if old := p.TokenFor(t.OrgID); old != nil {
		if old.APIToken != t.APIToken {
			p.forgetLegacy(old.APIToken)
		}
		*old = t
		return true
	}
	p.Tokens = append(p.Tokens, t)
	return false
}

// forgetLegacy 清掉与被移除令牌相同的旧版单令牌字段：本机不留失效令牌，也避免下次又被迁回来。
func (p *Profile) forgetLegacy(token string) {
	if p.APIToken == token {
		p.APIToken = ""
	}
}

// RemoveToken 移除某组织的令牌（只在令牌一致时移除，避免并发时删掉刚换上的新令牌；token 为空则不比对）。
func (p *Profile) RemoveToken(orgID, token string) bool {
	for i, t := range p.Tokens {
		if t.OrgID == orgID && (token == "" || t.APIToken == token) {
			p.forgetLegacy(t.APIToken)
			p.Tokens = append(p.Tokens[:i], p.Tokens[i+1:]...)
			return true
		}
	}
	return false
}

// File 是配置文件结构。
type File struct {
	Current  string              `yaml:"current,omitempty"`
	Profiles map[string]*Profile `yaml:"profiles,omitempty"`
}

// Resolved 是合并后的生效配置，Sources 记录每项的来源（flag/env/file）。
type Resolved struct {
	Profile string
	BaseURL string
	// OrgID 只来自本条命令的 --org-id。
	OrgID string
	// APIToken 是环境变量令牌，或尚未迁移的旧版单个令牌；按组织选用见 Tokens。
	APIToken string
	// Tokens 是配置文件里各组织的令牌。
	Tokens    []OrgToken
	AgentName string
	Insecure  bool
	Sources   map[string]string
	// IgnoredOrg 列出被忽略的旧组织设置（环境变量 / 配置文件），供 doctor 提示。
	IgnoredOrg []string
}

// Dir 返回配置目录，默认 ~/.jiufire。
func Dir() (string, error) {
	if dir := os.Getenv(EnvHome); dir != "" {
		return dir, nil
	}
	home, err := os.UserHomeDir()
	if err != nil {
		return "", err
	}
	return filepath.Join(home, ".jiufire"), nil
}

// Path 返回配置文件路径。
func Path() (string, error) {
	dir, err := Dir()
	if err != nil {
		return "", err
	}
	return filepath.Join(dir, "config.yaml"), nil
}

// Load 读取配置文件，不存在时返回空配置。
func Load() (*File, error) {
	path, err := Path()
	if err != nil {
		return nil, err
	}
	f := &File{Profiles: map[string]*Profile{}}
	data, err := os.ReadFile(path)
	if errors.Is(err, os.ErrNotExist) {
		return f, nil
	}
	if err != nil {
		return nil, err
	}
	if err := yaml.Unmarshal(data, f); err != nil {
		return nil, fmt.Errorf("配置文件格式错误 %s: %w", path, err)
	}
	if f.Profiles == nil {
		f.Profiles = map[string]*Profile{}
	}
	return f, nil
}

// Save 以 0600 权限原子写入配置文件。
func Save(f *File) error {
	path, err := Path()
	if err != nil {
		return err
	}
	if err := os.MkdirAll(filepath.Dir(path), 0o700); err != nil {
		return err
	}
	data, err := yaml.Marshal(f)
	if err != nil {
		return err
	}
	// 每次写独立的临时文件再改名：多个对话同时保存时不会互相写坏
	tmp, err := os.CreateTemp(filepath.Dir(path), "config-*.tmp")
	if err != nil {
		return err
	}
	defer os.Remove(tmp.Name())
	if _, err := tmp.Write(data); err != nil {
		tmp.Close()
		return err
	}
	if err := tmp.Close(); err != nil {
		return err
	}
	if err := os.Chmod(tmp.Name(), 0o600); err != nil {
		return err
	}
	return os.Rename(tmp.Name(), path)
}

// ProfileName 按 参数 > 环境变量 > 文件 current > default 确定配置名。
func ProfileName(flag string, f *File) string {
	switch {
	case flag != "":
		return flag
	case os.Getenv(EnvProfile) != "":
		return os.Getenv(EnvProfile)
	case f != nil && f.Current != "":
		return f.Current
	default:
		return DefaultProfile
	}
}

// Resolve 合并参数、环境变量与配置文件；组织只取本条命令的 orgIDFlag。
func Resolve(profileFlag, baseURLFlag, orgIDFlag string) (*Resolved, error) {
	f, err := Load()
	if err != nil {
		return nil, err
	}
	name := ProfileName(profileFlag, f)
	p := f.Profiles[name]
	if p == nil {
		p = &Profile{}
	}
	r := &Resolved{Profile: name, Sources: map[string]string{}}
	r.BaseURL = pick(r.Sources, "base_url", baseURLFlag, os.Getenv(EnvBaseURL), p.BaseURL)
	r.OrgID = pick(r.Sources, "org_id", orgIDFlag, "", "")
	if strings.TrimSpace(os.Getenv(EnvLegacyOrgID)) != "" {
		r.IgnoredOrg = append(r.IgnoredOrg, "环境变量 "+EnvLegacyOrgID)
	}
	if strings.TrimSpace(p.LegacyOrgID) != "" {
		r.IgnoredOrg = append(r.IgnoredOrg, "配置文件 org_id")
	}
	r.APIToken = pick(r.Sources, "api_token", "", os.Getenv(EnvAPIToken), p.APIToken)
	r.Tokens = append([]OrgToken(nil), p.Tokens...)
	if r.Sources["api_token"] == "unset" && len(r.Tokens) > 0 {
		r.Sources["api_token"] = "file"
	}
	r.AgentName = pick(r.Sources, "agent_name", "", os.Getenv(EnvAgentName), p.AgentName)
	r.BaseURL = strings.TrimRight(strings.TrimSpace(r.BaseURL), "/")
	r.BaseURL = strings.TrimSuffix(r.BaseURL, "/api")
	r.Insecure = os.Getenv(EnvInsecure) == "1"
	return r, nil
}

// pick 取第一个非空值并记录来源。
func pick(sources map[string]string, key, flag, env, file string) string {
	switch {
	case strings.TrimSpace(flag) != "":
		sources[key] = "flag"
		return strings.TrimSpace(flag)
	case strings.TrimSpace(env) != "":
		sources[key] = "env"
		return strings.TrimSpace(env)
	case strings.TrimSpace(file) != "":
		sources[key] = "file"
		return strings.TrimSpace(file)
	default:
		sources[key] = "unset"
		return ""
	}
}

// Set 设置某个配置项。
func (p *Profile) Set(key, value string) error {
	switch key {
	case "base_url":
		p.BaseURL = value
	case "org_id":
		return errOrgNotConfig
	case "api_token":
		return errors.New("令牌按组织保存：由你执行 jiufire config add-token <令牌>（会自动识别令牌所属组织，其他组织的令牌保留）")
	case "agent_name":
		name, ok := NormalizeAgentName(value)
		if !ok {
			return fmt.Errorf("不支持的 agent_name %q，只能从以下名称中选择：%s（不在列表中的助手填 %s）",
				value, strings.Join(SupportedAgents, "、"), AgentOther)
		}
		p.AgentName = name
	default:
		return fmt.Errorf("未知配置项 %q，可用：%s", key, strings.Join(Keys, ", "))
	}
	return nil
}

// Get 读取某个配置项。
func (p *Profile) Get(key string) (string, error) {
	switch key {
	case "base_url":
		return p.BaseURL, nil
	case "org_id":
		return "", errOrgNotConfig
	case "api_token":
		masked := make([]string, 0, len(p.Tokens))
		for _, t := range p.Tokens {
			masked = append(masked, fmt.Sprintf("%s(%s)=%s", t.OrgName, t.OrgID, MaskToken(t.APIToken)))
		}
		return strings.Join(masked, "; "), nil
	case "agent_name":
		return p.AgentName, nil
	default:
		return "", fmt.Errorf("未知配置项 %q，可用：%s", key, strings.Join(Keys, ", "))
	}
}

// ProfileNames 返回排序后的配置名。
func (f *File) ProfileNames() []string {
	names := make([]string, 0, len(f.Profiles))
	for name := range f.Profiles {
		names = append(names, name)
	}
	sort.Strings(names)
	return names
}

// MaskToken 只显示令牌前 11 位。
func MaskToken(token string) string {
	if token == "" {
		return ""
	}
	if len(token) <= 11 {
		return "***"
	}
	return token[:11] + "…"
}
