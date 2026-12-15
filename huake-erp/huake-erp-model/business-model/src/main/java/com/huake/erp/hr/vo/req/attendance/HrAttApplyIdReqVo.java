package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 考勤申请主键参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("考勤申请主键参数")
public class HrAttApplyIdReqVo {

    @NotNull(message = "{NotNull.HrAttApplyIdReqVo.id}")
    @ApiModelProperty("申请ID")
    private Long id;

    /**
     * 仅补卡正式提交传目标节点的考勤组版本ID，普通申请操作无需传入。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;


}
