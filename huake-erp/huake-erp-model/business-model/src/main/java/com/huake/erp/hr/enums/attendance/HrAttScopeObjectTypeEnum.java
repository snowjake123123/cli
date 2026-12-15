package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 考勤组人员范围明细对象类型。
 *
 * <p>ALL 是范围模式为「全部」时落下的虚拟声明行类型，它不对应任何具体组织对象，
 * object_id 固定为占位值 0：作用是让冲突检测的「声明对象比对」能识别出
 * 「两组都是全部」这种重叠，并让展开后的员工明细有 group_scope_id 可挂。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@AllArgsConstructor
public enum HrAttScopeObjectTypeEnum {
    DEPT(1, "部门"),
    USER(2, "人员"),
    ALL(3, "全部");

    private final Integer code;
    private final String name;
}
