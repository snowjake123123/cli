package com.huake.erp.model.workflow.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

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
public class PcsDeProcPageVo extends PageVO {

    @ApiModelProperty(value = "流程类型ID")
    private Long categoryId;

    @ApiModelProperty(value = "流程模型ID")
    private Long modelId;

    @ApiModelProperty(value = "流程名称")
    private String name;

    @ApiModelProperty(value = "是否启用，0启用，1禁用")
    private Integer isEnabled;

    @ApiModelProperty(value = "是否已删除，0-否，1是")
    private Integer isDeleted;
}
