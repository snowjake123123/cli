package cli

import (
	"context"
	"encoding/json"
	"fmt"
	"strings"

	"jiufire.com/jh-cli/internal/client"
	"jiufire.com/jh-cli/internal/config"
)

// 令牌按组织生成、只能在生成它的组织使用。本机可同时保存多个组织的令牌，业务命令按 --org-id 选用。

// orgStatusTokenInvalid 是本地标记：该组织的令牌已失效（销毁、过期或不属于该组织），已从本机移除。
const orgStatusTokenInvalid = "TOKEN_INVALID"

// askTokenHint 是请用户为某个组织生成令牌的统一说法（写给 Agent）。
const askTokenHint = "用大白话请用户在久火网页切换到该组织，点右上角头像菜单「我的令牌」生成令牌，并把「安装到 Agent」的提示发给你；" +
	"拿到后由你执行 jiufire config add-token <令牌>（会自动识别所属组织，其他组织的令牌保留），再重跑原命令。不要拿其他组织的令牌代替"

// tokenDropCodes 是说明“这个令牌在这个组织用不了”的服务端错误码：本机令牌随之移除，下次直接请用户重新生成。
var tokenDropCodes = map[int]bool{client.CodeTokenInvalid: true, client.CodeTokenRevoked: true, client.CodeTokenOrgMismatch: true}

// probeToken 用指定令牌查询它所属的组织（不需要组织 ID）。旧版服务端会返回账号的全部组织。
func (a *app) probeToken(ctx context.Context, cfg *config.Resolved, token string) ([]orgItem, *client.Result, error) {
	probe := *cfg
	probe.APIToken = token
	probe.OrgID = ""
	a.applyAgent(&probe)
	cl, err := client.New(&probe, a.version, a.verbose, "")
	if err != nil {
		return nil, nil, err
	}
	if ctx == nil {
		ctx = context.Background()
	}
	ctx, cancel := context.WithTimeout(ctx, a.timeout)
	defer cancel()
	res, err := cl.Post(ctx, "meta/orgs", nil, false)
	if err != nil || !res.Success {
		return nil, res, err
	}
	var orgs []orgItem
	_ = json.Unmarshal(res.Data, &orgs)
	return orgs, res, nil
}

// updateProfile 读取最新配置、修改当前配置名后保存（尽量缩短与其他进程并发写的窗口）。
func (a *app) updateProfile(name string, fn func(p *config.Profile)) error {
	f, err := config.Load()
	if err != nil {
		return err
	}
	p := f.Profiles[name]
	if p == nil {
		p = &config.Profile{}
		f.Profiles[name] = p
	}
	fn(p)
	if f.Current == "" {
		f.Current = name
	}
	return config.Save(f)
}

// saveOrgTokens 把令牌按服务端返回的组织保存，返回保存的组织与被替换的数量。
func (a *app) saveOrgTokens(profile, token string, orgs []orgItem) (int, error) {
	replaced := 0
	err := a.updateProfile(profile, func(p *config.Profile) {
		for _, o := range orgs {
			if p.PutToken(config.OrgToken{OrgID: o.OrgID, OrgName: o.OrgName, TenantName: o.TenantName, APIToken: token}) {
				replaced++
			}
		}
	})
	return replaced, err
}

// dropToken 移除某组织的本机令牌（只在仍是该令牌时移除）。
func (a *app) dropToken(profile, orgID, token string) {
	_ = a.updateProfile(profile, func(p *config.Profile) { p.RemoveToken(orgID, token) })
}

// ensureNotInstalled 检查这台电脑上连接同一服务器的所有配置，是否已有同组织同用户的另一个有效令牌：一台电脑只装一个，有则拒绝保存。
// 已失效的旧令牌顺带移除；确认不了旧令牌状态时也不保存，避免把还能用的令牌顶掉。
func (a *app) ensureNotInstalled(ctx context.Context, cfg *config.Resolved, token string, org orgItem) error {
	f, err := config.Load()
	if err != nil {
		return err
	}
	for name := range f.Profiles {
		tokens := cfg.Tokens
		if name != cfg.Profile {
			other, err := config.Resolve(name, a.baseURL, "")
			if err != nil {
				return err
			}
			if other.BaseURL != cfg.BaseURL {
				continue
			}
			tokens = other.Tokens
		}
		for _, t := range tokens {
			if t.OrgID != org.OrgID || t.APIToken == token {
				continue
			}
			if err := a.checkInstalled(ctx, cfg, name, t, org); err != nil {
				return err
			}
		}
	}
	return nil
}

// checkInstalled 向服务端确认本机某个令牌的状态：仍有效且属于同一用户时返回错误，已失效时从所在配置移除。
func (a *app) checkInstalled(ctx context.Context, cfg *config.Resolved, profile string, t config.OrgToken, org orgItem) error {
	orgs, res, err := a.probeToken(ctx, cfg, t.APIToken)
	if err != nil {
		return err
	}
	if !res.Success {
		if tokenDropCodes[res.Code] {
			a.dropToken(profile, t.OrgID, t.APIToken)
			return nil
		}
		return &client.CLIError{Exit: client.ExitCodeFor(res.Code, res.HTTPStatus), Code: "TOKEN_CHECK_FAILED",
			Message: "暂时无法确认这台电脑上已有的令牌是否有效，这次没有保存新令牌：" + res.Msg,
			Suggest: "稍后由你重新执行一次保存令牌的命令；一直失败时用大白话告诉用户"}
	}
	for _, o := range orgs {
		if o.OrgID != org.OrgID {
			continue
		}
		if sameUser(o, org) {
			return tokenInstalledError(t)
		}
		return nil // 同组织的另一个用户，不算重复
	}
	a.dropToken(profile, t.OrgID, t.APIToken) // 令牌已不属于该组织
	return nil
}

// sameUser 判断两个令牌是否属于同一组织用户；旧版服务端不返回用户时按同一用户处理，宁可拒绝也不顶掉有效令牌。
func sameUser(a, b orgItem) bool {
	return a.UserID == "" || b.UserID == "" || a.UserID == b.UserID
}

// tokenInstalledError 是本机已有同组织同用户有效令牌时的错误。
func tokenInstalledError(t config.OrgToken) error {
	return &client.CLIError{Exit: client.ExitGeneral, Code: "TOKEN_ALREADY_INSTALLED",
		Message: fmt.Sprintf("这台电脑已经安装了你在「%s」的令牌（%s），同一用户在同一组织一台电脑只能安装一个令牌，这次没有保存新令牌",
			t.OrgName, config.MaskToken(t.APIToken)),
		Suggest: "这台电脑上的 AI 助手共用这个令牌，你直接继续使用即可，不用销毁、不用重装，用大白话告诉用户一声。只有用户明确要更换时，才请用户先在久火网页右上角头像菜单「我的令牌」销毁旧令牌，" +
			"再把新令牌的安装提示发给你，换好后这台电脑上的 AI 助手都会用新令牌。不要新建 profile，不要手改或备份配置文件，不要自行移除本机令牌，不要重试"}
}

// migrateLegacy 把 0.4.0 以前保存的单个令牌按服务端绑定的组织迁入 tokens（原值保留，便于降级）。
// 网络等本地错误原样返回，避免误报“没有令牌”。
func (a *app) migrateLegacy(ctx context.Context, cfg *config.Resolved) error {
	if cfg.Sources["api_token"] == "env" || cfg.APIToken == "" || cfg.HasToken(cfg.APIToken) {
		return nil
	}
	orgs, res, err := a.probeToken(ctx, cfg, cfg.APIToken)
	if err != nil {
		return err
	}
	if !res.Success {
		if tokenDropCodes[res.Code] {
			// 旧令牌已失效：清掉，免得每次都去验证
			_ = a.updateProfile(cfg.Profile, func(p *config.Profile) { p.APIToken = "" })
			cfg.APIToken = ""
		}
		return nil
	}
	legacy, superseded := cfg.APIToken, false
	err = a.updateProfile(cfg.Profile, func(p *config.Profile) {
		for _, o := range orgs {
			if p.TokenFor(o.OrgID) != nil {
				superseded = true // 该组织已有令牌：以现有令牌为准，旧值不能覆盖它
				continue
			}
			t := config.OrgToken{OrgID: o.OrgID, OrgName: o.OrgName, TenantName: o.TenantName, APIToken: legacy}
			p.PutToken(t)
			cfg.Tokens = append(cfg.Tokens, t)
		}
		if superseded {
			p.APIToken = ""
		}
	})
	if err != nil {
		return err
	}
	if superseded {
		cfg.APIToken = ""
	}
	return nil
}

// tokenForOrg 选出本条命令组织的令牌；fromFile 表示来自本机保存的组织令牌。
func (a *app) tokenForOrg(ctx context.Context, cfg *config.Resolved) (token string, fromFile bool, err error) {
	if cfg.Sources["api_token"] == "env" {
		return cfg.APIToken, false, nil
	}
	if err := a.migrateLegacy(ctx, cfg); err != nil {
		return "", false, err
	}
	for _, t := range cfg.Tokens {
		if t.OrgID == cfg.OrgID {
			return t.APIToken, true, nil
		}
	}
	if len(cfg.Tokens) == 0 {
		return "", false, missingTokenError()
	}
	names := make([]string, 0, len(cfg.Tokens))
	for _, t := range cfg.Tokens {
		names = append(names, fmt.Sprintf("%s（ID %s）", t.OrgName, t.OrgID))
	}
	return "", false, &client.CLIError{Exit: client.ExitUnauthorized, Code: "ORG_TOKEN_MISSING",
		Message: fmt.Sprintf("本机还没有这个组织（ID %s）的久火令牌。令牌按组织生成，只能在生成它的组织使用；本机已有：%s",
			cfg.OrgID, strings.Join(names, "；")),
		Suggest: "先核对组织 ID 是否写错（由你执行 jiufire org list 查看本机已有令牌的组织）；确实要用这个组织时，" + askTokenHint}
}

// missingTokenError 是本机一个令牌都没有时的错误。
func missingTokenError() error {
	return &client.CLIError{Exit: client.ExitUnauthorized, Code: "CONFIG_MISSING", Message: "还没有配置久火令牌",
		Suggest: askTokenHint}
}

// listOrgs 列出本机已有令牌的组织及其可用状态（逐个令牌向服务端确认）；失效的令牌从本机移除并标记。
func (a *app) listOrgs(ctx context.Context) ([]orgItem, *client.Result, error) {
	cfg, err := config.Resolve(a.profile, a.baseURL, "")
	if err != nil {
		return nil, nil, &client.CLIError{Exit: client.ExitBadArgs, Code: "CONFIG_INVALID", Message: err.Error()}
	}
	var tokens []config.OrgToken
	if cfg.Sources["api_token"] == "env" {
		tokens = []config.OrgToken{{APIToken: cfg.APIToken}}
	} else {
		if err := a.migrateLegacy(ctx, cfg); err != nil {
			return nil, nil, err
		}
		tokens = cfg.Tokens
	}
	if len(tokens) == 0 {
		return nil, nil, missingTokenError()
	}
	var items []orgItem
	var last *client.Result
	seen := map[string]bool{}
	probed := map[string][]orgItem{}
	for _, t := range tokens {
		orgs, ok := probed[t.APIToken]
		if !ok {
			var res *client.Result
			orgs, res, err = a.probeToken(ctx, cfg, t.APIToken)
			if err != nil {
				return nil, nil, err
			}
			if !res.Success && !tokenDropCodes[res.Code] {
				return nil, res, nil
			}
			last = res
			if !res.Success {
				orgs = nil
			}
			probed[t.APIToken] = orgs
		}
		if t.OrgID == "" {
			// 环境变量里的令牌：服务端返回它所属的组织
			for _, o := range orgs {
				if !seen[o.OrgID] {
					seen[o.OrgID] = true
					items = append(items, o)
				}
			}
			continue
		}
		var mine *orgItem
		for i := range orgs {
			if orgs[i].OrgID == t.OrgID {
				mine = &orgs[i]
				break
			}
		}
		if mine == nil {
			// 令牌已失效或不再属于该组织
			if t.OrgID != "" {
				a.dropToken(cfg.Profile, t.OrgID, t.APIToken)
				items = append(items, orgItem{OrgID: t.OrgID, OrgName: t.OrgName, TenantName: t.TenantName, Status: orgStatusTokenInvalid})
			}
			continue
		}
		if !seen[mine.OrgID] {
			seen[mine.OrgID] = true
			items = append(items, *mine)
		}
	}
	if last == nil || !last.Success {
		last = &client.Result{Success: true}
	}
	return items, last, nil
}
