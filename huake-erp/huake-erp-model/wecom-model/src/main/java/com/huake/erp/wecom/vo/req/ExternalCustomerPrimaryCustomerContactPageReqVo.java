package com.huake.erp.wecom.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * 分页查询企微客户主关联ERP客户档案联系人请求。
 *
 * @author sunxk
 * @since 2026-08-13
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ExternalCustomerPrimaryCustomerContactPageReqVo extends PageVO {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message =
            "{NotNull.ExternalCustomerPrimaryCustomerContactPageReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty(value = "企微外部联系人ID", required = true)
    @NotNull(message =
            "{NotNull.ExternalCustomerPrimaryCustomerContactPageReqVo.externalCustomerId}")
    private Long externalCustomerId;
}
