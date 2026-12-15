package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * APP 自动打卡触发响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP自动打卡触发响应")
public class HrAttAutoTriggerRespVo extends HrAttPunchSubmitRespVo {

    @ApiModelProperty("触发节点ID")
    private Long nodeId;
}
