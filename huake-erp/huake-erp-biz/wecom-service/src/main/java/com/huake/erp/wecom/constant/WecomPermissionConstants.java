package com.huake.erp.wecom.constant;

/**
 * 企业微信菜单按钮权限标识。
 *
 * @author sunxk
 * @since 2026-08-04
 */
public final class WecomPermissionConstants {

    public static final String CORP_BIND = "wecom:corp-app:bind";
    public static final String CORP_UNBIND = "wecom:corp-app:unbind";
    public static final String CORP_CONFIG = "wecom:corp-app:config";
    public static final String SYNC_EXECUTE = "wecom:sync:execute";
    public static final String EMPLOYEE_VIEW = "wecom:employee:view";
    public static final String EMPLOYEE_UNMATCHED_VIEW = "wecom:employee:unmatched:view";
    public static final String EMPLOYEE_MATCH = "wecom:employee:match";
    public static final String EMPLOYEE_UNMATCH = "wecom:employee:unmatch";
    public static final String CUSTOMER_VIEW = "wecom:customer:view";
    public static final String CUSTOMER_UNMATCHED_VIEW = "wecom:customer:unmatched:view";
    public static final String CUSTOMER_RELATION = "wecom:customer:relation";
    public static final String CUSTOMER_PRIMARY = "wecom:customer:primary";
    public static final String CUSTOMER_OWNERSHIP = "wecom:customer:ownership";
    public static final String RESIGNATION_CONFIG = "wecom:resignation:config";
    public static final String RESIGNATION_HANDOVER = "wecom:resignation:handover";
    public static final String RESIGNATION_LOG = "wecom:resignation:log";
    public static final String SENSITIVE_INFO_VIEW = "wecom:sensitive:view";
    public static final String CALLBACK_CONFIG_RESET = "wecom:callback:reset";

    private WecomPermissionConstants() {
    }
}
