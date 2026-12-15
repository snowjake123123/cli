package com.huake.erp.risk.model.msg;

import com.huake.erp.model.base.msg.BaseErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 风控微服务错误码（独立命名空间 16850-16899）
 * <p>独立于主服务 {@code com.huake.erp.model.base.msg} 包，避免与 SysDingTalkErrorCode 等
 * 共享错误码在服务启动时的 DuplicateErrorCodeScanner 强校验中发生 code 冲突。</p>
 * <p>错误码区间约定：16900-16923 已被主服务 SysDingTalkErrorCode（钉钉对接）占用，
 * 风控错误码一律不得超出 16899，否则 i18n properties 中同 key 后者覆盖前者，会把钉钉文案冲掉。
 * 另 16895/16896 为网关风控协议业务码（拦截/人机验证，见 RiskControlGlobalFilter 与前端 request.js），
 * 其中 16896 不得用作 REST 错误码，否则前端会把该错误误判为「需要人机验证」弹验证窗。</p>
 *
 * @author workbuddy
 * @since 2026-08-11
 */
public interface RiskErrorCode extends BaseErrorCode {

    /*********************** 受控模块 16850-16859 **********************/
    ErrorCodeModel RISK_MODULE_NOT_EXIST = new ErrorCodeModel(16850, "受控模块不存在或已被删除");
    ErrorCodeModel RISK_MODULE_MENU_EXIST = new ErrorCodeModel(16851, "该菜单已被添加为受控模块，请勿重复添加");
    ErrorCodeModel RISK_MODULE_MENU_INVALID = new ErrorCodeModel(16852, "所选菜单不存在或不是可监控的功能菜单");
    ErrorCodeModel RISK_MODULE_LIMIT_INVALID = new ErrorCodeModel(16853, "默认日限额需为 0-99999 之间的整数，0 表示不监控");
    ErrorCodeModel RISK_MODULE_IN_USE = new ErrorCodeModel(16854, "该模块已配置覆盖限额或白名单，请先清理后再删除");
    // 风控事件段溢出码（事件段 16890-16899 中 16896 被网关协议码占用后溢出一位）
    ErrorCodeModel RISK_EVENT_PENDING_NOT_FOUND = new ErrorCodeModel(16855, "未找到该模块对应的待验证事件");

    /*********************** 全局梯次 16860-16869 **********************/
    ErrorCodeModel RISK_TIER_ITEM_EMPTY = new ErrorCodeModel(16860, "请至少配置一条梯次规则");
    ErrorCodeModel RISK_TIER_ITEM_LIMIT = new ErrorCodeModel(16861, "梯次规则最多支持 10 条");
    ErrorCodeModel RISK_TIER_TRIGGER_INVALID = new ErrorCodeModel(16862, "梯次触发值不合法：百分比取值 1-999，绝对值需为正整数");
    ErrorCodeModel RISK_TIER_TRIGGER_DUPLICATE = new ErrorCodeModel(16863, "梯次触发值重复，请检查后重新提交");
    ErrorCodeModel RISK_TIER_TRIGGER_NOT_ASC = new ErrorCodeModel(16864, "同类型梯次的触发值必须递增");
    ErrorCodeModel RISK_TIER_LOCK_HOURS_INVALID = new ErrorCodeModel(16865, "强制锁定时长需为 1-24 之间的整数");
    ErrorCodeModel RISK_TIER_NOTIFY_CHANNEL_EMPTY = new ErrorCodeModel(16866, "请至少选择一种通知方式");

    /*********************** 覆盖限额 16870-16872 **********************/
    ErrorCodeModel RISK_OVERRIDE_LIMIT_INVALID = new ErrorCodeModel(16870, "覆盖限额需为 1-99999 之间的整数");
    ErrorCodeModel RISK_OVERRIDE_SCOPE_INVALID = new ErrorCodeModel(16871, "覆盖维度对象不存在，请刷新后重试");
    ErrorCodeModel RISK_OVERRIDE_EXIST = new ErrorCodeModel(16872, "该对象在此模块下已存在覆盖限额，请直接修改");

    /*********************** 人机交互验证 16873-16878（原 16900-16905，避让钉钉错误码段） **********************/
    ErrorCodeModel RISK_CAPTCHA_RULE_NOT_EXIST = new ErrorCodeModel(16873, "人机交互验证规则不存在或已被删除");
    ErrorCodeModel RISK_CAPTCHA_RULE_EXIST = new ErrorCodeModel(16874, "该模块已配置人机交互验证规则，请直接修改");
    ErrorCodeModel RISK_CAPTCHA_WINDOW_INVALID = new ErrorCodeModel(16875, "窗口期需为 10-3600 秒之间的整数");
    ErrorCodeModel RISK_CAPTCHA_THRESHOLD_INVALID = new ErrorCodeModel(16876, "触发阈值需为 1-999 之间的整数");
    ErrorCodeModel RISK_CAPTCHA_MODULE_INVALID = new ErrorCodeModel(16877, "所选受控模块不存在或未启用监控");
    ErrorCodeModel RISK_CAPTCHA_CODE_ERROR = new ErrorCodeModel(16878, "图片验证码错误或已过期，请刷新后重试");

    /*********************** 模拟操作 16879（原 16910） **********************/
    ErrorCodeModel RISK_SIMULATE_ACTION_INVALID = new ErrorCodeModel(16879, "模拟动作不合法：仅支持 ACCESS/UNLOCK/CAPTCHA");

    /*********************** 白名单 16880-16883 **********************/
    ErrorCodeModel RISK_WHITELIST_USER_INVALID = new ErrorCodeModel(16880, "白名单用户不存在或已离职");
    ErrorCodeModel RISK_WHITELIST_EXIST = new ErrorCodeModel(16881, "该用户在此模块下已存在白名单记录");
    ErrorCodeModel RISK_WHITELIST_MODULE_EMPTY = new ErrorCodeModel(16882, "请至少选择一个豁免模块");
    ErrorCodeModel RISK_WHITELIST_ROLE_INVALID = new ErrorCodeModel(16883, "白名单角色不存在或已停用");

    /*********************** 风控事件 16890-16899 **********************/
    ErrorCodeModel RISK_EVENT_NOT_EXIST = new ErrorCodeModel(16890, "风控事件不存在或已被删除");
    ErrorCodeModel RISK_EVENT_NOT_BLOCKED = new ErrorCodeModel(16891, "该事件当前不处于拦截中状态，无需解锁");
    ErrorCodeModel RISK_UNLOCK_REASON_INVALID = new ErrorCodeModel(16892, "解锁原因最多 200 个字符");
    ErrorCodeModel RISK_UNLOCK_DURATION_INVALID = new ErrorCodeModel(16893, "解锁时长不合法，仅支持 1小时/4小时/今日剩余时间");
    ErrorCodeModel RISK_UNLOCK_BUSY = new ErrorCodeModel(16894, "该记录正在解锁处理中，请稍后重试");
    ErrorCodeModel RISK_BLOCKED_TIP = new ErrorCodeModel(16895, "您今日在该模块的浏览量已达上限，操作已被拦截，请联系管理员解锁");
    // 16896 为网关「人机交互验证」协议业务码（RISK_CHALLENGE_CODE），保留，不得用作错误码
    ErrorCodeModel RISK_EVENT_CANCEL_FORBIDDEN = new ErrorCodeModel(16897, "该事件当前状态不允许取消(仅拦截中可取消)");
    ErrorCodeModel RISK_EVENT_CANCEL_REASON_INVALID = new ErrorCodeModel(16898, "取消原因最多 200 个字符");
    ErrorCodeModel RISK_EVENT_NOT_PENDING_CHALLENGE = new ErrorCodeModel(16899, "该事件不是待验证状态，无需回调");

    @Override
    void empty();

}