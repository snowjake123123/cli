package com.huake.erp.model.workflow.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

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
public class PcsReModelPageV2Vo extends PageVO {

    @ApiModelProperty(value = "系统单据ID")
    @NotNull(message = "{NotNull.PcsReModelPageV2Vo.billId}")
    private Long billId;

    @ApiModelProperty(value = "流程名称")
    private String name;

    @ApiModelProperty(value = "组织ID列表")
    List<Long> orgIdList;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "客户")
    private Boolean custom;

    @ApiModelProperty(value = "系统内置")
    private Boolean system;
}
