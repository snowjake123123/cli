package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 人员日结果异常类型。
 *
 * <p>对应 {@code hr_att_day_result.day_exception_type}。
 * 当日存在最终异常时记录最高优先级异常类型，与申请类日状态独立，
 * 无异常节点时为空。优先级
 * {@code 旷工迟到 &gt; 严重迟到 &gt; 缺卡 &gt; 迟到 &gt; 早退}。</p>
 *
 * <p>2026-10-14 新增，见《人员日结果固定段字段改造方案-v1.0.md》第 2.5 节。</p>
 *
 * @author lwk
 * @since 2026-10-14
 */
@Getter
@AllArgsConstructor
public enum HrAttDayExceptionTypeEnum {

    /** 旷工迟到，优先级最高。 */
    ABSENT_LATE(1, "旷工迟到", HrAttNodeResultEnum.ABSENT_LATE),
    /** 严重迟到。 */
    SEVERE_LATE(2, "严重迟到", HrAttNodeResultEnum.SEVERE_LATE),
    /** 缺卡。 */
    MISSING(3, "缺卡", HrAttNodeResultEnum.MISSING),
    /** 迟到。 */
    LATE(4, "迟到", HrAttNodeResultEnum.LATE),
    /** 早退，优先级最低。 */
    EARLY(5, "早退", HrAttNodeResultEnum.EARLY);

    /**
     * 异常类型编码。
     */
    private final Integer code;

    /**
     * 异常类型名称。
     */
    private final String name;

    /**
     * 对应的节点结果枚举。
     */
    private final HrAttNodeResultEnum nodeResult;

    /**
     * 按编码解析异常类型。
     *
     * @param code 异常类型编码
     * @return 异常类型，不存在时返回 {@code null}
     */
    public static HrAttDayExceptionTypeEnum getByCode(Integer code) {
        for (HrAttDayExceptionTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
