package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 班次当前管理配置引用的考勤组摘要。
 *
 * @author lwk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("班次引用组")
public class HrAttShiftReferenceGroupRespVo {

    /**
     * 稳定组ID。
     */
    @ApiModelProperty("考勤组ID")
    private Long groupId;

    /**
     * 最新管理名称。
     */
    @ApiModelProperty("考勤组名称")
    private String groupName;
}
