package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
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
@ApiModel(value = "CrmBlackListShieldingVo", description = "客户拉黑操作入参")
public class CrmBlackListShieldingReqVo {

    @NotNull
    @ApiModelProperty("客户id")
    @CustomerId
    private Long customerId;

    @ApiModelProperty("原因")
    @Reason
    private String reason;
}
