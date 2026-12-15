package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 假期余额动态列头（PRD 3.4.13.1：按当前组织启用且限额假期、按展示顺序生成）。
 *
 * @author lwk
 * @since 2026-09-14
 */
@Getter
@Setter
@ApiModel("假期余额动态列头")
public class HrAttBalanceColumnVo {

    /**
     * 假期类型ID（hr_att_leave_type.id）
     */
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    /**
     * 假期名称（当前设置）
     */
    @ApiModelProperty("假期名称（当前设置）")
    private String leaveName;

    /**
     * 请假时长单位：1天 2半天 3小时
     */
    @ApiModelProperty("请假时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    /**
     * 数值单位标签：天/小时（半天制固定为天）
     */
    @ApiModelProperty("数值单位标签：天/小时（半天制固定为天）")
    private String unitLabel;

    /**
     * 表头文案：{假期名称}（天）或 {假期名称}（小时）
     */
    @ApiModelProperty("表头文案：{假期名称}（天）或 {假期名称}（小时）")
    private String headerLabel;
}
