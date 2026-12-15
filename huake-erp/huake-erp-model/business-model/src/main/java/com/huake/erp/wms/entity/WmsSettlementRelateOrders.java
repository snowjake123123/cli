package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 物流结算表-关联订单（出库单/快递运输单/入库单的运输方案）(WmsSettlementRelateOrders)
 *
 * @author wangkai
 * @since 2023-05-25
 */

@Data
@TableName(value = "wms_settlement_relate_orders")
@ApiModel(value = "WmsSettlementRelateOrders", description = "物流结算表-关联订单（出库单/快递运输单/入库单的运输方案）")
public class WmsSettlementRelateOrders implements Serializable {
    @Serial
    private static final long serialVersionUID = 343903819386820236L;

    @TableId(value = "relate_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "relate_id")
    private Long relateId;

    @ApiModelProperty(value = "源单ID")
    private Long orderId;

    @ApiModelProperty(value = "源单类型 BizSourceBillTypeEnum")
    private Integer orderType;

    @ApiModelProperty(value = "源单编号 销售订单编号/采购退货单编号/生产退货单编号/采购订单编号/生产任务单编号/销售退货单编号")
    private String orderCode;

    @ApiModelProperty(value = "物流结算单ID")
    private Long settlementId;

    @ApiModelProperty(value = "费用项目id 调基础资料-费用项目")
    private Long costTypeId;

    @ApiModelProperty(value = "费用项目名称 调基础资料-费用项目")
    private String costTypeName;

    @ApiModelProperty(value = "金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal amount;
    
    @ApiModelProperty(value = "正负符号，数据库默认+")
    private String symbol;

    @ApiModelProperty(value = "金额-本位币")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal bcAmount;

    @ApiModelProperty(value = "结算金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal settlementAmount;

    @ApiModelProperty(value = "结算金额-本位币")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal bcSettlementAmount;

    @ApiModelProperty(value = "销售订单制单人ID")
    private Long saleCreateBy;

    @ApiModelProperty(value = "销售订单制单人名称")
    private String saleCreateName;

    @ApiModelProperty(value = "费用分摊额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal apportionedAmount;

    @ApiModelProperty(value = "费用分摊额-本位币")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal bcApportionedAmount;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "备注")
    private String remark;

    /**
     * 币别
     */
    @JsonIgnore
    @TableField(exist = false)
    private String currency;
}
