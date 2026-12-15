package com.huake.erp.wecom.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 离职员工分管客户分页请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel("离职员工分管客户分页请求")
public class ResignationManagedCustomerPageReqVo extends PageVO {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationManagedCustomerPageReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "离职企微员工ID", required = true)
    @NotNull(message = "{NotNull.ResignationManagedCustomerPageReqVo.handoverInternalUserId}")
    private Long handoverInternalUserId;

    @ApiModelProperty("企微客户名称、ERP客户编码或名称关键字")
    private String keyword;
}
