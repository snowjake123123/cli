package com.huake.erp.agent.field;

import lombok.Getter;

import java.util.List;
import java.util.Optional;

/**
 * 一个写操作的完整字段清单
 *
 * @author kian
 * @since 2026-10-30
 */
@Getter
public class AgentFieldSet {

    /** 动作，如 customer.create */
    private final String action;

    /** 「字段配置」中的单据编码（sys_rule_bill.bill_code），无字段配置时为 null */
    private final String billCode;

    /** 按依赖顺序排列（被依赖的字段在前） */
    private final List<AgentFieldDef> fields;

    public AgentFieldSet(String action, String billCode, List<AgentFieldDef> fields) {
        this.action = action;
        this.billCode = billCode;
        this.fields = fields;
    }

    public Optional<AgentFieldDef> field(String key) {
        return fields.stream().filter(f -> f.getKey().equalsIgnoreCase(key)).findFirst();
    }
}
