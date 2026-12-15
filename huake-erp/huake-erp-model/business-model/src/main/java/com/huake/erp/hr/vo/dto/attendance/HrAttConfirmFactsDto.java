package com.huake.erp.hr.vo.dto.attendance;

import com.alibaba.fastjson2.annotation.JSONField;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 确认底稿的申请与打卡事实聚合。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmFactsDto {
    @JSONField(serialize = false)
    @ApiModelProperty("批量查询所属用户，仅内部归集，不参与既有事实哈希")
    private Long userId;
    @ApiModelProperty("请假申请单数")
    private Integer leaveApplyCount;
    @ApiModelProperty("外出申请单数")
    private Integer outApplyCount;
    @ApiModelProperty("出差申请单数")
    private Integer travelApplyCount;
    @ApiModelProperty("加班申请单数")
    private Integer overtimeApplyCount;
    @ApiModelProperty("补卡申请单数")
    private Integer patchCount;
    @JSONField(serialize = false)
    @ApiModelProperty("月内外勤打卡次数，仅批量预取，不重复参与申请JSON哈希")
    private Integer fieldPunchCount;
}
