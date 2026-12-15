package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 出运计划单-基础信息表(WmsInvoiceBase)
 *
 * @author wangkai
 * @since 2023-04-26
 */

@Data
@TableName(value = "wms_invoice_base")
@ApiModel(value = "WmsInvoiceBase", description = "出运计划单-基础信息表")
public class WmsInvoiceBase implements Serializable {
    @Serial
    private static final long serialVersionUID = -10053929648291594L;

    @TableId(value = "invoice_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long invoiceId;

    @ApiModelProperty(value = "发货单类型 0-普通单 1-合并单")
    private Integer invoiceType;

    @ApiModelProperty(value = "是否被合并 true-是 false-否")
    private Boolean isMerged;

    @ApiModelProperty(value = "母单ID/合并单ID，当是否被合并=1时生效")
    private Long parentId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instanceId;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    private Long billDate;

    @ApiModelProperty(value = "单据状态 1-未完成 2-执行中 3-已完成 5-已作废")
    private Integer billStatus;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "销售订单类型")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单Id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "赠品单主单类型")
    private Integer giveSaleType;

    @ApiModelProperty(value = "赠品单主单ID")
    private Long giveSaleId;

    @ApiModelProperty(value = "赠品单主单编号")
    private String giveSaleCode;

    @ApiModelProperty(value = "源制单人ID")
    private Long sourceCreateBy;

    @ApiModelProperty(value = "源制单人名称")
    private String sourceCreateName;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "客户原始id")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "国家id")
    private Long countryId;

    @ApiModelProperty(value = "国家名称")
    private String countryName;

    @ApiModelProperty(value = "交货日期")
    private Long deliveryDate;

    @ApiModelProperty(value = "销售订单交货日期")
    @TableField(exist = false)
    private Date saleDeliveryDate;

    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(value = "删除标志;0未刪除 1已刪除")
    private Integer deleteFlag;

    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty(value = "跟单员名称")
    @TableField(exist = false)
    private String followerName;

    @ApiModelProperty(value = "创建时间")
    private Long createTime;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("收款状态")
    @TableField(exist = false)
    private Integer collectionStatus;

    @ApiModelProperty("拣配状态")
    private Integer packingStatus;

    @ApiModelProperty("出库状态")
    private Integer shipmentStatus;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

    @ApiModelProperty("目的国名称")
    private String destinationCountryName;

    @ApiModelProperty("目的港口id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long destinationPortId;

    @ApiModelProperty("目的港口名称")
    private String destinationPortName;

    @ApiModelProperty("装运港口id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long portShipmentId;

    @ApiModelProperty("装运港口名称")
    private String portShipmentName;

    @ApiModelProperty("是否报关 false 否 true 是")
    private Boolean isDeclareCustoms;

    @ApiModelProperty("是否商检 false 否 true 是")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Boolean isCommodityInspection;

    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    private Integer formCommerce;

    @ApiModelProperty("贸易性质 0:自营出口 1: 代理出口")
    private Integer natureTrade;

    @ApiModelProperty("货值总金额")
    private BigDecimal amount;

    @ApiModelProperty("货值总金额-本位币")
    private BigDecimal bcAmount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("是否首个发货单 true是 false否，由发货单拆单以后生成都是false，销售订单直接生成的是true")
    @JsonIgnore
    private Boolean isFirst;

    @ApiModelProperty(value = "更新人")
    private Long updateBy;

    @ApiModelProperty(value = "更新时间")
    private Long updateTime;

    @ApiModelProperty(value = "组织id")
    @JsonIgnore
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty(value = "子单")
    @TableField(exist = false)
    @JsonIgnore
    private List<WmsInvoiceBase> children;

    @ApiModelProperty(value = "子单ID")
    @TableField(exist = false)
    private List<Long> childIdList;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "出运日期")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date shipmentDate;

    @ApiModelProperty("入库单id")
    private Long entryId;
}
