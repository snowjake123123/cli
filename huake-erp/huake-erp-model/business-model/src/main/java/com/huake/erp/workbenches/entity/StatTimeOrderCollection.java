package com.huake.erp.workbenches.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 实时收款信息表
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("stat_time_order_collection")
@ApiModel(value = "StatTimeOrderCollection对象", description = "实时收款信息表")
public class StatTimeOrderCollection implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 用户id
     */
    @ApiModelProperty(value = "认领人id")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty(value = "认领人名称")
    private String userName;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "关联订单id")
    @TableField("sale_order_id")
    private Long saleOrderId;

    /**
     * 源单类型
     */
    @ApiModelProperty(value = "关联订单类型")
    @TableField("sale_order_type")
    private Integer saleOrderType;

    @ApiModelProperty(value = "关联订单编号")
    @TableField("sale_order_code")
    private String saleOrderCode;

    @ApiModelProperty(value = "关联订单制单人id")
    private Long saleOrderCreateBy;

    @ApiModelProperty(value = "关联订单制单人")
    private String saleOrderCreateName;

    @ApiModelProperty(value = "销售订单客户Id")
    private Long saleOrderCustomerId;

    @ApiModelProperty(value = "客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty(value = "销售订单客户名称")
    private String saleOrderCustomerName;

    @ApiModelProperty(value = "对应 销售订单id")
    @TableField("source_true_sale_order_id")
    private Long sourceTrueSaleOrderId;

    @ApiModelProperty(value = "对应 销售订单类型")
    @TableField("source_true_sale_order_type")
    private Integer sourceTrueSaleOrderType;

    @ApiModelProperty(value = "国家")
    private String countryName;

    /**
     * 部门id
     */
    @ApiModelProperty(value = "部门id")
    @TableField("dept_id")
    private Long deptId;

    @ApiModelProperty(value = "部门")
    private String deptName;


    @ApiModelProperty(value = "收汇金额")
    private BigDecimal remittanceAmount;

    @ApiModelProperty(value = "币别")
    private String currencyName;
    /**
     * 结汇金额(人民币)
     */
    @ApiModelProperty(value = "结汇金额")
    @TableField("arrival_amount")
    private BigDecimal arrivalAmount;

    @ApiModelProperty(value = "本位币别名称")
    private String standardCurrencyName;

    @ApiModelProperty(value = "收款人认领单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date collectionClaimOrderDate;

    @ApiModelProperty(value = "收款人认领单id")
    private Long collectionClaimOrderId;

    @ApiModelProperty(value = "收款人认领单Code")
    private String collectionClaimOrderCode;

    /**
     * 到账日期
     */
    @ApiModelProperty(value = "到账日期")
    @TableField("receive_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    /**
     * 销售类型：1 样品单 2 新签订单 3 复购订单
     */
    @ApiModelProperty(value = "销售类型：1 样品单 2 新签订单 3 复购订单")
    @TableField("sale_type")
    private Integer saleType;

    @ApiModelProperty(value = "收款单提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitTime;

    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty(value = "是否作废")
    private Integer isCancel;


}
