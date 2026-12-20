package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * AI Agent CLI 通道错误码 87000-87099
 *
 * <p>CLI 按错误码映射退出码，新增或调整时同步 jh-cli 的退出码表。</p>
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/agent.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/agent_en.properties
 *
 * @author kian
 * @since 2026-10-20
 */
public interface AgentErrorCode extends BaseErrorCode {

    /** 写操作需要用户确认（预览），data 为预览内容 */
    ErrorCodeModel CONFIRM_REQUIRED = new ErrorCodeModel(87001, "写操作需要确认，请向用户展示预览并取得同意后带确认令牌重新执行");
    /** 令牌无效 */
    ErrorCodeModel TOKEN_INVALID = new ErrorCodeModel(87002, "API令牌无效、已过期或已销毁（账号修改密码后，原有令牌会全部销毁），请在ERP「我的令牌」重新生成");
    /** 缺少组织 ID */
    ErrorCodeModel ORG_REQUIRED = new ErrorCodeModel(87003, "未指定组织：每次操作都需要指明使用哪个组织");
    /** 组织不属于令牌账号 */
    ErrorCodeModel ORG_NOT_BELONG = new ErrorCodeModel(87004, "当前账号不属于该组织");
    /** 未开通或未授权 AI Agent 服务 */
    ErrorCodeModel SERVICE_NOT_AUTHORIZED = new ErrorCodeModel(87005, "未开通或未被授权使用 AI Agent 服务：{0}");
    /** 请求过于频繁 */
    ErrorCodeModel RATE_LIMITED = new ErrorCodeModel(87006, "请求过于频繁，请稍后再试");
    /** 无功能权限 */
    ErrorCodeModel FORBIDDEN = new ErrorCodeModel(87007, "没有该功能权限，请联系管理员授权");
    /** 数据不存在或无权查看 */
    ErrorCodeModel NOT_FOUND = new ErrorCodeModel(87008, "数据不存在或无权查看");
    /** 参数错误 */
    ErrorCodeModel PARAM_INVALID = new ErrorCodeModel(87009, "参数错误：{0}");
    /** CLI 版本过低 */
    ErrorCodeModel CLI_VERSION_TOO_LOW = new ErrorCodeModel(87010, "久火命令行工具版本过低（最低支持 {0}），需要升级后才能继续使用");
    /** 确认令牌不存在或已过期 */
    ErrorCodeModel CONFIRM_EXPIRED = new ErrorCodeModel(87011, "确认令牌不存在或已过期，请重新预览");
    /** 确认令牌与当前用户、组织或动作不符 */
    ErrorCodeModel CONFIRM_MISMATCH = new ErrorCodeModel(87012, "确认令牌与当前用户、组织或操作不符");
    /** 参数在预览后被修改 */
    ErrorCodeModel CONFIRM_BODY_MISMATCH = new ErrorCodeModel(87013, "参数已变更，请重新预览");
    /** 同一确认令牌正在执行 */
    ErrorCodeModel CONFIRM_IN_PROGRESS = new ErrorCodeModel(87014, "该操作正在执行，请稍后查询结果");
    /** 令牌数量已达上限 */
    ErrorCodeModel TOKEN_LIMIT_EXCEEDED = new ErrorCodeModel(87015, "API令牌数量已达上限（{0}个），请先销毁不用的令牌");
    /** 未知字典名 */
    ErrorCodeModel DICT_UNKNOWN = new ErrorCodeModel(87016, "未知的字典：{0}，可用：{1}");
    /** 令牌不存在 */
    ErrorCodeModel TOKEN_NOT_EXIST = new ErrorCodeModel(87017, "令牌不存在或已销毁");
    /** 字典值非法 */
    ErrorCodeModel DICT_CODE_INVALID = new ErrorCodeModel(87018, "{0} 的取值 {1} 不存在（字典 {2}）");
    /** 令牌无法查看明文（生成时未保存密文，或服务端密钥变更） */
    ErrorCodeModel TOKEN_NOT_VIEWABLE = new ErrorCodeModel(87019, "该令牌无法查看明文，如已遗忘请销毁后重新生成");

    ErrorCodeModel WRITE_QUOTA_MINUTE = new ErrorCodeModel(87020, "写操作过于频繁，每分钟最多 {0} 次，请稍后再试");

    ErrorCodeModel WRITE_QUOTA_DAY = new ErrorCodeModel(87021, "今日写操作已达上限 {0} 次，请明天再试");

    ErrorCodeModel SERVER_BUSY = new ErrorCodeModel(87022, "久火服务繁忙，请稍后再试");

    /** 账号在该组织的用户已被禁用 */
    ErrorCodeModel USER_DISABLED_IN_ORG = new ErrorCodeModel(87023, "你在组织「{0}」的用户已被禁用，令牌在该组织不可用，请联系该组织管理员启用");

    /** 组织或所在租户已停用 */
    ErrorCodeModel ORG_UNAVAILABLE = new ErrorCodeModel(87024, "组织「{0}」或其所在租户已停用，令牌在该组织不可用");

    /** 账号在所有组织均已禁用，令牌已自动销毁 */
    ErrorCodeModel TOKEN_AUTO_REVOKED = new ErrorCodeModel(87025, "你在该组织的用户已被禁用或移出组织，该组织下的API令牌已自动销毁");

    /** 必填缺失或取值无法匹配字典，data 为问题清单 */
    ErrorCodeModel FIELDS_INVALID = new ErrorCodeModel(87026, "字段校验未通过：{0}。补齐或修正后重新预览（{1}）");

    /** 令牌只能在生成它的组织使用 */
    ErrorCodeModel TOKEN_ORG_MISMATCH = new ErrorCodeModel(87027, "该令牌属于其他组织，不能在这个组织使用；请在该组织的「我的令牌」生成令牌");

    /** CLI 触发风控频率冷却或列表/详情日额度，data/消息含等待时间 */
    ErrorCodeModel RISK_RATE_LIMITED = new ErrorCodeModel(87028, "操作过于频繁，已被临时冷却或达到当日额度：{0}");

    /** CLI 命中风控锁定（模块/用户级），需等待解锁或联系管理员 */
    ErrorCodeModel RISK_BLOCKED = new ErrorCodeModel(87029, "当前操作已被风控限制：{0}");

    /** 风控服务不可用且命中 fail-closed 保护，敏感查询被拒绝 */
    ErrorCodeModel RISK_UNAVAILABLE = new ErrorCodeModel(87030, "风控服务暂不可用，为保护敏感数据已暂停本次操作，请稍后再试");

    /** 写请求仍携带服务端返回的脱敏占位符，不能作为真实值保存 */
    ErrorCodeModel MASK_PLACEHOLDER_REJECTED = new ErrorCodeModel(87031, "提交内容仍是脱敏占位符（如 ***@、***1234、已隐藏），不能作为真实联系方式保存；请填写完整真实值，未修改的字段请不要回传，或在 ERP 网页端编辑");

    /** 公海客户仅开放公司基本信息，联系人/跟进/报价/订单等业务记录一律不返回 */
    ErrorCodeModel POOL_PUBLIC_ONLY = new ErrorCodeModel(87032, "公海仅提供公司基本信息（公司名/国家/行业/官网），查看联系方式、跟进记录、报价与订单请走私海入口或先在 ERP 认领该客户");
}
