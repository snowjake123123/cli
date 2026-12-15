package com.huake.erp.follower.enums;

import com.huake.erp.model.base.msg.BaseErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 跟单配置错误码（95000 ~ 95999）
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/follower.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/follower_en.properties
 *
 * @author system
 * @since 2026-04-10
 */
public interface FollowerErrorCode extends BaseErrorCode {

    /**
     * 跟单配置基础错误码 95000 - 95099
     */
    ErrorCodeModel CONFIG_NOT_EXIST = new ErrorCodeModel(95000, "跟单配置不存在");
    ErrorCodeModel VERSION_CONFLICT = new ErrorCodeModel(95001, "配置已被 {0} 于 {1} 修改，当前页面数据已过期，请点击刷新获取最新配置");
    ErrorCodeModel MANAGER_DISABLED = new ErrorCodeModel(95002, "管理用户已被禁用，请重新指定");
    ErrorCodeModel SCOPE_EMPTY = new ErrorCodeModel(95003, "跟单范围不能为空，至少选择一个单据");
    ErrorCodeModel FOLLOWER_USER_EMPTY = new ErrorCodeModel(95004, "跟单人员不能为空，至少选择一个启用用户");
    ErrorCodeModel DIRECT_RULE_TARGET_EMPTY = new ErrorCodeModel(95005, "被分配对象不能为空，至少选择一个启用对象");
    ErrorCodeModel DIRECT_RULE_FOLLOWER_EMPTY = new ErrorCodeModel(95006, "跟单人员不能为空，至少选择一个启用用户");
    ErrorCodeModel HAS_DISABLED_ITEMS = new ErrorCodeModel(95007, "跟单人员/定向分配规则中存在已被禁用的人员/部门，保存后将自动移除，是否继续");
    ErrorCodeModel FOLLOWER_USER_LIMIT_EXCEEDED = new ErrorCodeModel(95008, "跟单人员最多选择50人");
    ErrorCodeModel DIRECT_RULE_TARGET_LIMIT_EXCEEDED = new ErrorCodeModel(95009, "被分配对象最多选择50个");
    ErrorCodeModel DIRECT_RULE_FOLLOWER_LIMIT_EXCEEDED = new ErrorCodeModel(95010, "跟单员最多选择20人");
    ErrorCodeModel INVALID_ALLOCATION_RULE_TYPE = new ErrorCodeModel(95011, "无效的分配规则类型");
    ErrorCodeModel DIRECT_RULE_AT_LEAST_ONE = new ErrorCodeModel(95012, "定向分配模式下至少需要添加一条规则");
    ErrorCodeModel CONFIG_SWITCH_OFF = new ErrorCodeModel(95013, "跟单配置未开启");

    /**
     * 变更跟单员错误码 95014 - 95099
     */
    ErrorCodeModel CHANGE_FOLLOWER_SAME = new ErrorCodeModel(95014, "新跟单员与原跟单员一致，请重新选择新跟单员");
    ErrorCodeModel CHANGE_FOLLOWER_DISABLED = new ErrorCodeModel(95015, "跟单员已被禁用，请重新选择");
    ErrorCodeModel CHANGE_FOLLOWER_LIMIT_EXCEEDED = new ErrorCodeModel(95016, "最多支持同时修改1000条，请缩小筛选范围重新尝试");

    @Override
    void empty();
}
