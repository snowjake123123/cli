package client

import "fmt"

// 退出码约定（与 SKILL.md、服务端错误码 87xxx 对应）。
const (
	ExitOK           = 0
	ExitGeneral      = 1
	ExitBadArgs      = 2
	ExitUnauthorized = 3
	ExitForbidden    = 4
	ExitNotFound     = 5
	ExitNeedConfirm  = 6
	ExitRateLimited  = 7
	ExitUnavailable  = 8
	ExitUpgrade      = 9
)

// 服务端 Agent 错误码。
const (
	CodeConfirmRequired     = 87001
	CodeTokenInvalid        = 87002
	CodeOrgRequired         = 87003
	CodeOrgNotBelong        = 87004
	CodeNotAuthorized       = 87005
	CodeRateLimited         = 87006
	CodeForbidden           = 87007
	CodeNotFound            = 87008
	CodeParamInvalid        = 87009
	CodeVersionTooLow       = 87010
	CodeConfirmTokenInvalid = 87011
	CodeConfirmParamChanged = 87013
	CodeDictUnknown         = 87016
	CodeDictInvalid         = 87018
	CodeWriteQuotaMin       = 87020
	CodeWriteQuotaDay       = 87021
	CodeServerBusy          = 87022
	CodeUserDisabled        = 87023
	CodeOrgUnavailable      = 87024
	CodeTokenRevoked        = 87025
	CodeFieldsInvalid       = 87026
	CodeTokenOrgMismatch    = 87027
	CodeRiskRateLimited     = 87028
	CodeRiskBlocked         = 87029
	CodeRiskUnavailable     = 87030
	CodeMaskPlaceholder     = 87031
	CodePoolPublicOnly      = 87032
)

// ExitCodeFor 把服务端错误码与 HTTP 状态映射为退出码。
func ExitCodeFor(code, httpStatus int) int {
	switch code {
	case CodeConfirmRequired:
		return ExitNeedConfirm
	case CodeTokenInvalid, CodeTokenRevoked:
		return ExitUnauthorized
	case CodeOrgRequired, CodeParamInvalid, CodeDictUnknown, CodeDictInvalid, CodeFieldsInvalid,
		CodeMaskPlaceholder:
		return ExitBadArgs
	case CodeOrgNotBelong, CodeTokenOrgMismatch, CodeNotAuthorized, CodeForbidden, CodeUserDisabled, CodeOrgUnavailable,
		CodePoolPublicOnly:
		return ExitForbidden
	case CodeNotFound:
		return ExitNotFound
	case CodeRateLimited, CodeWriteQuotaMin, CodeWriteQuotaDay, CodeServerBusy,
		CodeRiskRateLimited, CodeRiskBlocked:
		return ExitRateLimited
	case CodeVersionTooLow:
		return ExitUpgrade
	case CodeRiskUnavailable, 502, 503, 504:
		// 服务端以 HTTP 200 包装的下游服务不可用（如 Feign 调用失败），或风控 fail-closed 拒绝。
		return ExitUnavailable
	}
	switch {
	case httpStatus == 401:
		return ExitUnauthorized
	case httpStatus == 403:
		return ExitForbidden
	case httpStatus == 404:
		return ExitNotFound
	case httpStatus == 426:
		return ExitUpgrade
	case httpStatus == 429:
		return ExitRateLimited
	case httpStatus >= 500:
		return ExitUnavailable
	}
	return ExitGeneral
}

// SuggestForCode 优先按服务端错误码给出针对性建议，没有专门建议时按退出码归类。
func SuggestForCode(code, exit int) string {
	switch code {
	case CodeTokenInvalid:
		return "令牌无效、已过期或已销毁（已从本机移除；改过密码的账号令牌会全部销毁）：用大白话请用户在久火网页切换到要用的组织，点右上角头像菜单「我的令牌」生成新令牌并发给你，由你执行 jiufire config add-token <令牌>；不要重试"
	case CodeOrgRequired:
		return "未指定组织：由你执行 jiufire org list，按用户说的组织在每条业务命令加 --org-id <组织ID>；用户没说清就用大白话问他用哪个组织"
	case CodeOrgNotBelong:
		return "账号不在该组织：由你执行 jiufire org list 重新对应组织 ID，改用正确的 --org-id；不要重试原命令"
	case CodeTokenOrgMismatch:
		return "令牌属于其他组织，不能在这个组织用（本机保存的这个组织的令牌已移除）：由你执行 jiufire org list 看本机已有令牌的组织；确实要用这个组织时，" +
			"用大白话请用户在久火网页切换到该组织，点右上角头像菜单「我的令牌」生成令牌并发给你，由你执行 jiufire config add-token <令牌> 后重跑。不要重试原命令"
	case CodeNotAuthorized:
		return "用户在该组织未被授权使用 AI Agent 服务（错误信息已说明是租户、组织还是用户未授权）：用大白话告诉用户需联系管理员授权，或问他是否换本机已有令牌的其他组织（由你执行 jiufire org list 列出）。不要重试"
	case CodeForbidden:
		return "当前账号在 ERP 中没有该功能权限，与网页端一致；请联系管理员授权，不要重试"
	case CodeUserDisabled:
		return "用户在该组织已被禁用（不是未授权）：用大白话告诉用户需联系该组织管理员启用，或问他是否换本机已有令牌的其他组织（由你执行 jiufire org list 列出）。不要重试"
	case CodeOrgUnavailable:
		return "该组织或其所在租户已停用：用大白话告诉用户，问他是否换本机已有令牌的其他组织（由你执行 jiufire org list 列出）。不要重试"
	case CodeTokenRevoked:
		return "用户在该组织已被禁用，该组织的令牌已自动销毁（已从本机移除；其他组织的令牌不受影响）：告诉用户需联系该组织管理员启用，" +
			"启用后在该组织的久火网页右上角头像菜单「我的令牌」重新生成令牌并发给你，由你执行 jiufire config add-token <令牌>"
	case CodeFieldsInvalid:
		return "按 error.issues 逐项用大白话向用户确认（说字段中文名，不提 key 和命令）：MISSING 是缺少必填（网页同样必填），向用户要值；" +
			"INVALID 是取值在系统字典/档案中找不到唯一匹配，从 candidates 里请用户选，或由你执行 jiufire meta options <写操作> <key> 查询；" +
			"由你用 --set key=值 补上后重跑同一命令。不要自行编造取值"
	case CodeRiskRateLimited:
		return "已触发服务端频率冷却或当日额度限制：按服务端提示的等待时间暂停，不要循环重试、不要并行执行多个 jiufire 命令；到时间后最多再试一次，仍被拒绝就停止并用大白话告知用户"
	case CodeRiskBlocked:
		return "当前账号在该组织/模块已被风控锁定：不要重试；按服务端提示的解锁时间等待自动解锁，或让用户联系管理员在风控后台解锁/临时放行"
	case CodeRiskUnavailable:
		return "风控服务暂不可用，服务端按保护策略拒绝了本次敏感查询：不要立即重试，稍等后再试；若持续出现，让用户联系管理员检查风控服务（jh-risk）"
	case CodeMaskPlaceholder:
		return "提交内容里包含服务端返回的脱敏掩码（如 ***@、****1234、已隐藏），不能当作真实值保存：不要原样重试；" +
			"用大白话向用户索要该联系方式的完整真实值后用 --set 重新预览确认，若该字段本次不修改就从参数中移除，" +
			"或建议用户在 ERP 网页端直接编辑"
	case CodeConfirmTokenInvalid, CodeConfirmParamChanged:
		return "由你去掉 --confirm 重新执行命令获取新的预览，向用户展示后再确认"
	case CodePoolPublicOnly:
		return "该客户在公海：公海只提供公司名/国家/行业/官网，不提供联系人、跟进、报价与订单。" +
			"不要重试 contacts/overview/followups；如用户确实需要联系方式或业务记录，用大白话说明需要走私海入口或先在 ERP 认领该客户"
	}
	return SuggestFor(exit)
}

// SuggestFor 返回错误对应的下一步建议。建议是写给 Agent 的：命令由 Agent 执行，需要用户决定的用大白话问，不让用户执行命令。
func SuggestFor(exit int) string {
	switch exit {
	case ExitUnauthorized:
		return "令牌无效或已过期（改过密码的账号令牌会全部销毁）：用大白话请用户在久火网页切换到要用的组织，点右上角头像菜单「我的令牌」生成新令牌并发给你，由你执行 jiufire config add-token <令牌>；不要重试"
	case ExitForbidden:
		return "当前账号没有该功能权限或未开通 AI Agent 服务，请联系管理员；不要重试"
	case ExitNotFound:
		return "数据不存在或无权查看，可先用 search/list 命令定位"
	case ExitBadArgs:
		return "参数有误：由你查看该命令的 --help 或执行 jiufire meta dict 查可用取值，修正后重试一次"
	case ExitRateLimited:
		return "请求过于频繁、服务繁忙或已达写操作配额：由你稍等片刻后再执行一次，不要循环重试，也不要并行执行多个 jiufire 命令；仍失败就用大白话告诉用户稍后再试"
	case ExitUnavailable:
		return "服务暂不可用，请稍后再试，不要循环重试"
	case ExitUpgrade:
		return "久火命令行工具需要升级：用大白话问用户是否现在升级，同意后由你执行 jiufire upgrade，再重跑原命令"
	}
	return ""
}

// CLIError 是带退出码的本地错误（配置缺失、网络失败等）。
type CLIError struct {
	Exit    int
	Code    string
	Message string
	Suggest string
}

func (e *CLIError) Error() string {
	return fmt.Sprintf("%s: %s", e.Code, e.Message)
}
