package com.huake.erp.model.workflow.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * 流程分页查询入参
 *
 * @author wangkai
 * @since 2023-02-24
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(description = "部署-流程分页查询入参")
public class PcsReModelPageVo extends PageVO {

    @ApiModelProperty(value = "流程分类ID")
    @NotNull(message = "{NotNull.PcsReModelPageVo.categoryId}")
    private Long categoryId;

    @ApiModelProperty(value = "流程名称")
    private String name;
}
