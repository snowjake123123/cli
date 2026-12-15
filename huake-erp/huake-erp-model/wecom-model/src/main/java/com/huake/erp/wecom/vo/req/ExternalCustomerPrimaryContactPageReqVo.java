package com.huake.erp.wecom.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 分页查询企微客户主关联档案联系人请求。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ExternalCustomerPrimaryContactPageReqVo extends PageVO {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerPrimaryContactPageReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message = "{NotNull.ExternalCustomerPrimaryContactPageReqVo.externalCustomerId}")
    private Long externalCustomerId;

    @ApiModelProperty(value = "档案类型：CUSTOMER、SUPPLIER、CARRIER、PROVIDER", required = true)
    @NotBlank(message = "{NotBlank.ExternalCustomerPrimaryContactPageReqVo.archiveType}")
    private String archiveType;
}
