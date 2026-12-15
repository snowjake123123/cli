package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 采购订单相关交易信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("采购订单相关交易信息实体类")
@TableName("biz_purchase_order_trade")
public class BizPurchaseOrderTrade implements Serializable {

    @Serial
    private static final long serialVersionUID = -4749529428451601935L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("purchase_id")
    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @TableField(value = "clause_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("订单条款id")
    private Long clauseId;

    @TableField(value = "clause_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("订单条款名称")
    private String clauseName;

    @TableField("clause_content")
    @ApiModelProperty("订单条款内容")
    private String clauseContent;

    @TableField("replenish_clause_content")
    @ApiModelProperty("补充条款内容")
    private String replenishClauseContent;

    @TableField(value = "delivery_date", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @TableField(exist = false)
    @ApiModelProperty("格式化交货日期（打印模板用）")
    private String formatDeliveryDate;

    @TableField("tenant_id")
    @ApiModelProperty("租户号")
    private Long tenantId;

}
