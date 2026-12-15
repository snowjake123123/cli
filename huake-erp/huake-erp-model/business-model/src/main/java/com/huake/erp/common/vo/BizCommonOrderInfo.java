package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@ApiModel(value = "BizCommonOrderInfo", description = "单据统一查询对象")
public class BizCommonOrderInfo extends OrderUserInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8336322204413771569L;

    @ApiModelProperty("单据ID")
    private Long orderId;

    @ApiModelProperty("单据类型")
    private Integer orderType;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

}
