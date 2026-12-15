package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-02
 */
@Getter
@Setter
@ToString
@ApiModel("销售订单直发信息响应实体类")
public class BizSaleDirectShipmentsVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1127757522227266872L;

    @ApiModelProperty("销售订单id")
    private Long id;

    @ApiModelProperty("是否工厂直发 true 是 false 否")
    private Boolean isFactoryDirect;

}
