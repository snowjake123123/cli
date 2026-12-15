package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购退货单-选择采购订单-分页查询
 *
 * @author wangkai
 * @since 2023-06-15
 */
@Getter
@Setter
@ToString
@ApiModel("采购退货单-选择采购订单-分页查询")
public class BizPurchaseListGeneralResp implements Serializable {
    private static final long serialVersionUID = 7384354298964675864L;

    /**
     * 采购订单ID
     */
    @ApiModelProperty("采购订单ID")
    private Long id;
    /**
     * 订单编号
     */
    @ApiModelProperty("采购订单编号")
    private String code;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;
    /**
     * 单据状态
     */
    @ApiModelProperty("单据状态")
    private Integer billStatus;
    /**
     * 制单人ID
     */
    @ApiModelProperty("制单人ID")
    private Long preparedBy;
    /**
     * 制单人
     */
    @ApiModelProperty("制单人")
    private String preparedName;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;
    /**
     * 供货商编码
     */
    @ApiModelProperty("供货商编码")
    private String supplierCode;
    /**
     * 供货商名称
     */
    @ApiModelProperty("供货商名称")
    private String supplierName;
    /**
     * 来源单据编号
     */
    @ApiModelProperty("来源单据编号")
    private String sourceOrderCode;
    /**
     * 原制单人名称
     */
    @ApiModelProperty("原制单人名称")
    private String sourceCreateByName;
    /**
     * 采购金额
     */
    @ApiModelProperty("采购金额")
    private BigDecimal amount;
    /**
     * 币别ID
     */
    @ApiModelProperty("币别ID")
    private Long currencyId;
    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private String currencyName;
    /**
     * 付款状态
     */
    @ApiModelProperty("付款状态")
    private Integer paymentStatus;
    /**
     * 入库状态
     */
    @ApiModelProperty("入库状态")
    private Integer entryStatus;
}
