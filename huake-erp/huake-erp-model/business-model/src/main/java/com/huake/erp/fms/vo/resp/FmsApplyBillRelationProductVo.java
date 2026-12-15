package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 关联采购订单产品信息
 *
 * @author heyangyang
 * @since 2024-08-13
 */
@ToString
@Setter
@Getter
public class FmsApplyBillRelationProductVo implements Serializable {

    @TableField("relation_code")
    @ApiModelProperty("关联订单编号")
    private String relationCode;

    @ApiModelProperty(name = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("采购数量")
    @NoFormatBigDecimal
    private BigDecimal purchaseNum;

    @ApiModelProperty("订单金额")
    private BigDecimal orderPrice;

    @ApiModelProperty("币别名称")
    private String currencyName;

}
