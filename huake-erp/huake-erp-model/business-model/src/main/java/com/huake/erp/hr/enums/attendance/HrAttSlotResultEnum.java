package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 人员日结果固定段打卡结果。
 *
 * <p>对应 {@code hr_att_day_result.on1_result ~ off3_result}。该列把节点的
 * 申请覆盖（{@code hr_att_day_node.exempt_type}）与节点结果
 * （{@code hr_att_day_node.node_result}）合并为一个展示口径，
 * 编码按业务优先级从高到低排列，便于前端直接排序或着色。</p>
 *
 * <p>2026-10-14 新增，见《人员日结果固定段字段改造方案-v1.0.md》第 2.2 节。</p>
 *
 * @author lwk
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum HrAttSlotResultEnum {

    /** 请假（节点豁免类型为请假覆盖）。 */
    LEAVE(1, "请假", HrAttExemptTypeEnum.LEAVE_COVER.getCode()),
    /** 外出（节点豁免类型为外出覆盖）。 */
    OUT(2, "外出", HrAttExemptTypeEnum.OUT_COVER.getCode()),
    /** 出差（节点豁免类型为出差覆盖）。 */
    TRAVEL(3, "出差", HrAttExemptTypeEnum.TRAVEL_COVER.getCode()),
    /** 旷工迟到。 */
    ABSENT_LATE(4, "旷工迟到", HrAttNodeResultEnum.ABSENT_LATE.getCode()),
    /** 严重迟到。 */
    SEVERE_LATE(5, "严重迟到", HrAttNodeResultEnum.SEVERE_LATE.getCode()),
    /** 缺卡。 */
    MISSING(6, "缺卡", HrAttNodeResultEnum.MISSING.getCode()),
    /** 迟到。 */
    LATE(7, "迟到", HrAttNodeResultEnum.LATE.getCode()),
    /** 早退。 */
    EARLY(8, "早退", HrAttNodeResultEnum.EARLY.getCode()),
    /** 正常（正常打卡、无需打卡、异动豁免均归入正常）。 */
    NORMAL(9, "正常", HrAttNodeResultEnum.NORMAL.getCode());

    /**
     * 固定段结果编码。
     */
    private final Integer code;

    /**
     * 结果名称。
     */
    private final String name;

    /**
     * 映射的节点结果编码；申请覆盖类结果该值为豁免类型编码，不使用节点结果。
     */
    private final Integer sourceCode;

    /**
     * 按节点豁免类型解析固定段结果。
     *
     * <p>仅在节点 {@code exempt_flag=1} 时使用。异动豁免（4）与无需打卡日（5）
     * 不属于申请覆盖，归为正常。</p>
     *
     * @param exemptType 节点豁免类型编码
     * @return 固定段结果；非申请覆盖或无法识别时返回 {@link #NORMAL}
     */
    public static HrAttSlotResultEnum ofExemptType(Integer exemptType) {
        for (HrAttSlotResultEnum item : values()) {
            if (item.code <= TRAVEL.code && exemptType != null && exemptType.equals(item.sourceCode)) {
                return item;
            }
        }
        return NORMAL;
    }

    /**
     * 按节点结果解析固定段结果。
     *
     * @param nodeResult 节点结果编码
     * @return 固定段结果；节点结果为空表示尚未定型，返回 {@code null}
     */
    public static HrAttSlotResultEnum ofNodeResult(Integer nodeResult) {
        if (HrAttNodeResultEnum.normalize(nodeResult) == null) {
            return null;
        }
        for (HrAttSlotResultEnum item : values()) {
            if (item.code > TRAVEL.code && nodeResult.equals(item.sourceCode)) {
                return item;
            }
        }
        return null;
    }
}
