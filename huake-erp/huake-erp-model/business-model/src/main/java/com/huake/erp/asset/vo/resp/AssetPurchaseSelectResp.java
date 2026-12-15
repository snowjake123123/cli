package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 入库单可选采购单（放大镜候选：审核通过且未全部入库）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetPurchaseSelectResp", description = "入库单可选采购单")
public class AssetPurchaseSelectResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("采购单id（作为入库单的 sourceBillId 回传）")
    private Long purchaseOrderId;

    @ApiModelProperty("采购单号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("制单人姓名")
    private String preparedName;

    @ApiModelProperty("需求人姓名")
    private String requireUserName;

    @ApiModelProperty("期望到货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectArrivalDate;

    @ApiModelProperty("订单总额")
    private BigDecimal totalAmount;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("紧急程度 1正常 2加急 3非常紧急")
    private Integer urgency;

    @ApiModelProperty("入库状态 0未入库 1部分入库")
    private Integer entryStatus;
}
