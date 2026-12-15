package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 第一级判定：某人某天不生成任何打卡节点的原因。
 *
 * <p>本枚举的语义边界是「当日节点集合为空」，不区分「整天无需打卡」与
 * 「整天有节点但全部豁免」——后者节点集合非空，stopReason 为 null。</p>
 *
 * <p>本期只含 3 个取值，分别对应 HrAttPunchNeedResolver 的三个拦截分支。
 * 组配置开关（入职/离职日豁免、请假打卡方式等）在后续任务扩充，
 * 扩充方式为新增枚举值，不改动已有取值的语义。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@AllArgsConstructor
public enum HrAttPunchStopReasonEnum {

    /**
     * 未归组：owner.groupId 为空（对应 HrAttScopeResolver 抛 HR_ATT_PUNCH_NO_GROUP 的兜底分支）。
     */
    NO_GROUP(1, "未归组"),

    /**
     * 归属标记无需打卡：owner.needPunch = false（scope_item.scope_usage 命中无需打卡）。
     */
    NEED_PUNCH_FALSE(2, "无需打卡"),

    /**
     * 当日无适用班次：休息日或法定节假日，dayRule.shift 为空。
     */
    NO_SHIFT(3, "休息日");

    /**
     * 停打卡原因编码。
     */
    private final Integer code;

    /**
     * 停打卡原因名称。
     */
    private final String name;

    /**
     * 按编码取名称。
     *
     * @param code 编码
     * @return 名称，未匹配返回 null
     */
    public static String getNameByCode(Integer code) {
        for (HrAttPunchStopReasonEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item.getName();
            }
        }
        return null;
    }
}