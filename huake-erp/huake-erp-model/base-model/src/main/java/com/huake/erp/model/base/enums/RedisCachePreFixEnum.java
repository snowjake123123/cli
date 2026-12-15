package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 修改记录-模块枚举
 *
 * @author kimi
 * @since 2023-02-21
 **/
@Getter
@AllArgsConstructor
public enum RedisCachePreFixEnum {
    SYSTEM("sys", "系统设置", 0),
    PRODUCT("pd", "产品档案", 1),
    CRM("crm", "客户档案", 2),
    BP("bp", "业务伙伴", 3),
    CONTACT("contact", "联系人", 4),
    ORG("org", "公司管理", 5),
    ADDRESSEE("addressee", "收件信息", 6),
    MAIN_INDUSTRY("industry", "主营行业", 7);

    private final String cachePreFix;
    private final String moduleName;
    private final Integer cacheNo;
}
