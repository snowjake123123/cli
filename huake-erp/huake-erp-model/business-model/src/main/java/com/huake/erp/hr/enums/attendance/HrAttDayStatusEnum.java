package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 员工每日考勤综合状态。
 *
 * <p>对应 {@code hr_att_day_result.day_status}。判定顺序固定
 * {@code 请假 &gt; 外出 &gt; 出差 &gt; 异常 &gt; 正常}，命中即短路返回。
 * 同时存在申请覆盖与异常节点时优先取申请类型，异常细分由
 * {@link HrAttDayExceptionTypeEnum} 承载。</p>
 *
 * <p>2026-10-18追加6无需打卡：已归组休息/节假日无真实应打卡节点，
 * 且无更高优先申请或异常时使用；有加班点位不能按休息日期直接免卡。</p>
 *
 * <p>2026-10-14 变更：旧枚举「1正常 2异常 3休息 4无需打卡 5假勤」整体重定义，
 * 映射见《人员日结果固定段字段改造方案-v1.0.md》第 2.4 节。</p>
 *
 * @author lwk
 * @since 2026-08-12
 */
@Getter
@AllArgsConstructor
public enum HrAttDayStatusEnum {
    /** 请假：该业务日存在有效请假覆盖。 */
    LEAVE(1, "请假"),
    /** 外出：该业务日存在有效外出覆盖。 */
    OUT(2, "外出"),
    /** 出差：该业务日存在有效出差覆盖。 */
    TRAVEL(3, "出差"),
    /** 正常：无申请覆盖且无异常节点。 */
    NORMAL(4, "正常"),
    /** 异常：无申请覆盖，且存在旷工迟到、严重迟到、缺卡、迟到、早退任一节点。 */
    ABNORMAL(5, "异常"),
    /**
     * 休息日或节假日无需打卡，不适用于仍有加班应打卡节点的日期。
     */
    NO_PUNCH(6, "无需打卡");

    /**
     * 日结果编码。
     */
    private final Integer code;

    /**
     * 日结果名称。
     */
    private final String name;

    /**
     * 按编码解析日结果。
     *
     * @param code 日结果编码
     * @return 日结果，不存在时返回 {@code null}
     */
    public static HrAttDayStatusEnum getByCode(Integer code) {
        for (HrAttDayStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
