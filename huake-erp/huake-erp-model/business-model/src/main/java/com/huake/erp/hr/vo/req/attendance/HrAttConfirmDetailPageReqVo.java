package com.huake.erp.hr.vo.req.attendance;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 确认单详情页签分页请求。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("确认单详情页签分页请求")
public class HrAttConfirmDetailPageReqVo extends PageVO {
    @NotNull(message = "{NotNull.HrAttConfirmDetailReqVo.confirmId}")
    @ApiModelProperty(value = "确认单ID", required = true)
    private Long confirmId;
}

