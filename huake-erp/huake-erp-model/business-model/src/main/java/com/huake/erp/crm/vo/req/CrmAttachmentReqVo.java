package com.huake.erp.crm.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmAttachmentReqVo", description = "客户往来附件查询筛选参数")
public class CrmAttachmentReqVo {

    @NotNull(message = "{NotNull.CrmAttachmentReqVo.customerId}")
    @ApiModelProperty("客户id")
    private Long customerId;
}
