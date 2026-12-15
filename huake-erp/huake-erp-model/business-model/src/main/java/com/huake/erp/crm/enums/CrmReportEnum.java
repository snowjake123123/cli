package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报表枚举类
 *
 * @author heyangyang
 * @since 2024-06-21
 */

@Getter
@AllArgsConstructor
public enum CrmReportEnum {

    SOURCE_STATISTIC("客户来源统计表"),
    TYPE_STATISTIC("客户分类统计表"),
    All("全部");

    private final String statisticName;


}
