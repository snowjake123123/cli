package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 客户资产价值
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-27
 */
@Getter
@Setter
@ToString
@ApiModel("客户资产价值")
public class BizCrmAssetVal implements Serializable {
    @Serial
    private static final long serialVersionUID = -5802964418126357059L;

    @ApiModelProperty("月份")
    private Integer month;

    @ApiModelProperty("成交总额")
    private BigDecimal totalTransaction;

}
