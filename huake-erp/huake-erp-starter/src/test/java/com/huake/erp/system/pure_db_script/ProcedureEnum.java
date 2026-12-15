package com.huake.erp.system.pure_db_script;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 存储过程
 */
@Getter
public enum ProcedureEnum {

    GET_MAIL_SIGN("GET_MAIL_SIGN", "查询邮件签名内容"),
    GET_OPERATION_STATISTIC("GET_OPERATION_STATISTIC", "客户运营统计"),
    GET_OPERATION_STATISTIC_CHART("GET_OPERATION_STATISTIC_CHART", "客户运营统计-图表"),
    GET_SALE_TYPE_ANALYZE_STATISTIC("GET_SALE_TYPE_ANALYZE_STATISTIC", "销售订单统计表数据查询"),
    GET_SUPPLY_CHAIN_STATISTIC("GET_SUPPLY_CHAIN_STATISTIC", "供应链运维统计报表"),
    TODO_FINANCE("TODO_FINANCE", ""),
    TODO_LOGISTICS("TODO_LOGISTICS", ""),
    TODO_PENDING("TODO_PENDING", ""),
    TODO_QUALITY("TODO_QUALITY", ""),
    TODO_SALE("TODO_SALE", ""),
    TODO_STORAGE("TODO_STORAGE", ""),
    TODO_SUPPLY("TODO_SUPPLY", "");

    private final String procedureName;

    private final String procedureDesc;

    ProcedureEnum(String procedureName, String procedureDesc) {
        this.procedureName = procedureName;
        this.procedureDesc = procedureDesc;
    }

    public static final List<String> TYPE_ENUM_VALUE_LIST =
            Arrays.stream(ProcedureEnum.values()).map(ProcedureEnum::getProcedureName).toList();
}
