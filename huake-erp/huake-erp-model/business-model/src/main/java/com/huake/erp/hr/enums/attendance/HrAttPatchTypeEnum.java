package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 行政考勤补卡类型。
 *
 * <p>取值与 hr_att_group.patch_type 的逗号分隔白名单一致。
 * 严重迟到与旷工迟到归为迟到，库表注释亦如此约定。</p>
 *
 * @author lwk
 * @since 2026-09-29
 */
@Getter
@AllArgsConstructor
public enum HrAttPatchTypeEnum {

    MISSING(1, "缺卡"),
    LATE(2, "迟到"),
    EARLY(3, "早退"),
    NORMAL(4, "正常");

    private final Integer code;

    private final String name;

    /**
     * 按节点当前结果推导该节点唯一可用的补卡类型。
     *
     * <p>缺卡节点只能补缺卡，迟到族只能补迟到，早退只能补早退，正常只能补正常。
     * 无需打卡不产生异常，无对应补卡类型。</p>
     *
     * @param nodeResult 节点结果
     * @return 补卡类型；无对应关系时为空
     */
    public static HrAttPatchTypeEnum ofNodeResult(Integer nodeResult) {
        if (nodeResult == null) {
            return null;
        }
        if (HrAttNodeResultEnum.MISSING.getCode().equals(nodeResult)) {
            return MISSING;
        }
        if (HrAttNodeResultEnum.LATE.getCode().equals(nodeResult)
                || HrAttNodeResultEnum.SEVERE_LATE.getCode().equals(nodeResult)
                || HrAttNodeResultEnum.ABSENT_LATE.getCode().equals(nodeResult)) {
            return LATE;
        }
        if (HrAttNodeResultEnum.EARLY.getCode().equals(nodeResult)) {
            return EARLY;
        }
        if (HrAttNodeResultEnum.NORMAL.getCode().equals(nodeResult)) {
            return NORMAL;
        }
        return null;
    }
}