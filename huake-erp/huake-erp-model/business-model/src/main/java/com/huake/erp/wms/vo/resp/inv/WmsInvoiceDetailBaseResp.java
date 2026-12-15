package com.huake.erp.wms.vo.resp.inv;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 出运计划单详情
 *
 * @author wangkai
 * @since 2023-04-27
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class WmsInvoiceDetailBaseResp implements Serializable {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty(value = "id")
    private Long invoiceId;

    @ApiModelProperty(value = "发货单类型 0-普通单 1-合并单")
    private Integer invoiceType;

    @ApiModelProperty(value = "是否被合并 true-是 false-否")
    private Boolean isMerged;

    @ApiModelProperty(value = "母单ID/合并单ID，当是否被合并=1时生效")
    private Long parentId;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    private Long billDate;

    @ApiModelProperty(value = "单据日期")
    @JSONField(format = "yyyy-MM-dd")
    private Date documentData;

    @ApiModelProperty(value = "单据状态 0-未完成 1-执行中 2-已完成")
    private Integer billStatus;

    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty(value = "客户ID")
    private Long customerId;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "国家名称")
    private String countryName;

    @ApiModelProperty(value = "交货日期")
    private Long deliveryDate;

    @ApiModelProperty(value = "销售订单交货日期")
    @TableField(exist = false)
    private Date saleDeliveryDate;

    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "销售订单类型")
    private Integer saleType;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单类型名称")
    private String saleTypeName;

    @ApiModelProperty(value = "赠品单主单类型")
    private Integer giveSaleType;

    @ApiModelProperty(value = "赠品单主单编号")
    private String giveSaleCode;

    @ApiModelProperty(value = "赠品单主单类型名称")
    private String giveSaleTypeName;

    @ApiModelProperty(value = "源制单人ID")
    private Long sourceCreateBy;

    @ApiModelProperty(value = "源制单人名称")
    private String sourceCreateName;

    @ApiModelProperty(value = "源单类型")
    private Long sourceOrderId;

    @ApiModelProperty(value = "源单单号")
    private String sourceOrderCode;

    @ApiModelProperty(value = "源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

    @ApiModelProperty("目的国名称")
    private String destinationCountryName;

    @ApiModelProperty("目的港口id")
    private Long destinationPortId;

    @ApiModelProperty("目的港口名称")
    private String destinationPortName;

    @ApiModelProperty("装运港口id")
    private Long portShipmentId;

    @ApiModelProperty("装运港口名称")
    private String portShipmentName;

    @ApiModelProperty("是否报关 false 否 true 是")
    private Boolean isDeclareCustoms;

    @ApiModelProperty("是否商检 false 否 true 是")
    private Boolean isCommodityInspection;

    @ApiModelProperty("贸易方式 0:一般贸易 1:来料加工 2:进料加工 3:其他贸易")
    private Integer formCommerce;

    @ApiModelProperty("贸易性质 0:自营出口 1: 代理出口")
    private Integer natureTrade;

    @ApiModelProperty("货值总金额")
    private BigDecimal amount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;
    /**
     * 币别符号
     */
    @ApiModelProperty(value = "币别符号")
    @TableField(exist = false)
    private String currencySymbol;


    @ApiModelProperty(value = "子单ID")
    private List<Long> childIdList;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "出运日期")
    private Date shipmentDate;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instanceId;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty(value = "跟单员名称")
    private String followerName;

}
