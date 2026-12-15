package com.huake.erp.hr.vo.dto.attendance;

import com.alibaba.fastjson2.annotation.JSONField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 确认快照的假期类型事实。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmLeaveFactDto {
    @JSONField(serialize = false)
    @ApiModelProperty("批量查询所属用户，仅内部归集，不参与既有事实哈希")
    private Long userId;
    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;
    @ApiModelProperty("假期类型名称快照")
    private String leaveTypeName;
    @ApiModelProperty("一天换算分钟数")
    private Integer unitMinutes;
    @ApiModelProperty("申请单数")
    private Integer applyCount;
    @ApiModelProperty("请假分钟数")
    private Integer leaveMinutes;
}
