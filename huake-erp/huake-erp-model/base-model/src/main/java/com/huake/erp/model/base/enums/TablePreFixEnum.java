package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 修改记录-表前缀枚举
 *
 * @author kimi
 * @since 2023-02-21
 **/

@Getter
@AllArgsConstructor
public enum TablePreFixEnum {
    SYSTEM("sys_", "系统设置", 0),
    PRODUCT("pd_", "产品档案", 1),
    CRM("crm_", "客户档案", 2),
    BP("bp_", "业务伙伴", 3),
    ORG("org_", "公司管理", 7),
    MAIN_INDUSTRY("main_industry_", "主营行业", 8),
    BIZ("biz_", "业务状态变更", 9);

    private final String tablePreFix;
    private final String moduleName;
    private final Integer tableNo;


    /**
     * @param tableNo 根据表编号获取表名前缀
     * @return 表名前缀
     */
    public static String getTablePreFixByTableNo(Integer tableNo) {
        for (TablePreFixEnum codes : values()) {
            if (codes.getTableNo().equals(tableNo)) {
                return codes.getTablePreFix();
            }
        }
        return null;
    }


}
