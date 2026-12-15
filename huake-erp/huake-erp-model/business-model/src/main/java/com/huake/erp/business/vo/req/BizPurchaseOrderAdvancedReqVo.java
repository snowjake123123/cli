package com.huake.erp.business.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 采购订单高级搜索条件
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-13
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单高级搜索条件")
public class BizPurchaseOrderAdvancedReqVo implements Serializable {

    private static final long serialVersionUID = 7647535381599202935L;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTime;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;
    /**
     * 最小订单金额
     */
    @ApiModelProperty("采购金额，最小订单金额")
    private BigDecimal minAmount;
    /**
     * 最大订单金额
     */
    @ApiModelProperty("采购金额，最大订单金额")
    private BigDecimal maxAmount;
    /**
     * 采购类型
     */
    @ApiModelProperty("采购类型：0：出口采购 1：内销采购 2：库存采购 3：其他采购")
    private Integer purchaseType;
    /**
     * 制单人
     */
    @ApiModelProperty("制单人")
    private String createName;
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
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;
    /**
     * 单据来源类型；0：新增 12：内销 13：出口 -1：合并
     */
    @ApiModelProperty(value = "单据来源类型；0：新增 12：内销 13：出口 -1：合并", hidden = true)
    private List<Integer> sourceOrderType;
    /**
     * 原制单人
     */
    @ApiModelProperty("原制单人")
    private String sourceOrderBy;
    /**
     * 交货日期
     */
    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    public String getOrderCode() {
        return CharSequenceUtil.trim(orderCode);
    }

    public String getCreateName() {
        return CharSequenceUtil.trim(createName);
    }

    public String getSupplierCode() {
        return CharSequenceUtil.trim(supplierCode);
    }

    public String getSupplierName() {
        return CharSequenceUtil.trim(supplierName);
    }

    public String getSourceOrderCode() {
        return CharSequenceUtil.trim(sourceOrderCode);
    }

    public String getSourceOrderBy() {
        return CharSequenceUtil.trim(sourceOrderBy);
    }
}
