package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-09-11
 */
@Getter
@Setter
public class BizOrderRealTimeFollowerReqVo implements Serializable {

    @ApiModelProperty("制单人id")
    private Long preparerId;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("供货商id")
    private Long supplierId;

}
