package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-10-31
 */
@Getter
@Setter
public class BizClaimAndArrivesInfosForSaleProfitDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 192981967126893591L;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单日期")
    private Date orderDate;

    @ApiModelProperty(value = "订单类型： 收款认领单 34， 外汇到账单 35， 收款单：36")
    private Integer orderType;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitTime;

    @ApiModelProperty(value = "销售订单ID")
    private Long relatedOrderId;

    @ApiModelProperty(value = "销售订单code")
    private String relatedOrderCode;

    @ApiModelProperty(value = "货币名称")
    private String currencyName;

    /**
     * 收款认领关联明细 ID，用于定位缺少本位币手续费快照的记录。
     */
    private Long claimRelateId;

    /**
     * 认领明细的组织本位币手续费，缺少应有快照时为空。
     */
    @ApiModelProperty(value = "本位币手续费")
    private BigDecimal fee;

    /**
     * 历史手续费按旧保存汇率折为原标准币的金额，供本位币快照缺失时回退。
     */
    private BigDecimal legacyFee;

    @ApiModelProperty(value = "销售对应本位币金额")
    private BigDecimal actualStandardCurrencyAmount;

}
