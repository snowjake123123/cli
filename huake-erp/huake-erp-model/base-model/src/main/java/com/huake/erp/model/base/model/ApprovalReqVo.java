package com.huake.erp.model.base.model;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 审核入参对象
 *
 * @author kimi
 * @since 2023-03-13
 **/
@Getter
@Setter
@ToString
@ApiModel(value = "ApprovalReqVo", description = "审核入参对象")
public class ApprovalReqVo {
    /**
     * 提交审核的单据主键集合
     */
    @ApiModelProperty(value = "提交审核的单据主键集合")
    @NotEmpty(message = "{NotEmpty.ApprovalReqVo.ids}")
    private List<Long> ids;
    /**
     * 流程实例id
     */
    @ApiModelProperty(value = "流程实例id")
    @NotNull(message = "{NotNull.ApprovalReqVo.instanceId}")
    private Long instanceId;

}

