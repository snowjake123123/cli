package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 冲突客户信息VO
 *
 * @author lwk
 * @since 2026-02-25
 */
@Getter
@Setter
@ApiModel(value = "CrmCustomerConflictCustomerVo", description = "冲突客户信息VO")
public class CrmCustomerConflictCustomerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("客户ID")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户状态：0-私海，1-公海，2-静默，3-黑名单")
    private Integer customerStatus;

    @ApiModelProperty("客户状态名称")
    private String customerStatusName;
}
