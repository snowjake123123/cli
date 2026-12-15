package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 基础设置风险类型（PRD《PRD-考勤管理-考勤设置-PC-v2.19.md》§3.1.3 风险卡）。
 *
 * <p>template 为风险卡固定提示文案，动态数据用 {@code {}} 占位，由组装方按顺序替换
 * （如 {@code "{} 名考勤管理员已失效，请及时更换"} 替换后为 {@code "1 名考勤管理员已失效，请及时更换"}）。
 * 不含占位的文案表示该风险不携带动态数据。</p>
 *
 * <p>type 5/6/7（未加入考勤组、未决同级归属、加班规则待确认）依赖员工归属裁决引擎，
 * 本期不返回，等裁决落地后补。</p>
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@AllArgsConstructor
public enum HrAttRiskTypeEnum {
    NO_ADMIN(1, "无考勤管理员", "当前组织未配置有效考勤管理员"),
    ADMIN_INVALID(2, "考勤管理员失效", "{}名考勤管理员已失效，请及时更换"),
    NO_SHIFT(3, "无可用班次", "当前组织暂无可用班次"),
    NO_GROUP(4, "无有效考勤组", "当前组织暂无有效考勤组"),
    USER_NO_GROUP(5, "未加入考勤组", "{}名在职人员未命中任何考勤组"),
    GROUP_UNDECIDED(6, "未决同级归属", "{}名在职人员的考勤组归属待处理"),
    OVERTIME_UNCONFIRMED(7, "加班规则待确认", "{}名在职人员的加班规则待确认"),
    GROUP_LEADER_INVALID(8, "考勤组负责人失效", "{}个考勤组的负责人已失效"),
    PUNCH_METHOD_MISSING(9, "打卡方式缺失", "{}个考勤组未配置可用打卡方式"),
    REST_SHIFT_MISSING(10, "调休上班日缺少班次", "{}个调休上班日未配置可用班次"),
    HOLIDAY_MISSING(11, "节假日缺失", "{}年节假日数据未生成或已全部停用"),
    DEVICE_TO_CLEAN(12, "离职设备待清理", "{}台设备仍保留离职人员的历史绑定");

    private final Integer code;
    private final String name;

    /** 风险卡固定提示文案，动态数据用 {} 占位 */
    private final String template;
}
