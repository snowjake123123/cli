package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * @author wangkai
 * @since 2023-03-16
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysRuleBillPageReq", description = "系统单据-分页查询 入参")
public class SysRuleBillPageReq extends PageVO {

    @ApiModelProperty(value = "模块ID", required = true)
    @NotNull(message = "{NotNull.SysRuleBillPageReq.moduleId}")
    private Long moduleId;
}
