package com.huake.erp.agent.field;

/**
 * 字段校验问题类型（AgentFieldIssueVo.reason 取其名称）
 *
 * @author kian
 * @since 2026-10-30
 */
public enum AgentIssueReason {

    /** 缺少必填 */
    MISSING,

    /** 取值有误：格式不对或在字典/档案中找不到唯一匹配 */
    INVALID,

    /** 本组织字段配置已隐藏，网页上无法填写 */
    HIDDEN,

    /** 不支持的字段键 */
    UNKNOWN
}
