package com.huake.erp.report.vo.resp.purchase;

import com.alibaba.fastjson2.JSON;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 供货商询价报价产品行明细。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel("供货商询价报价产品行明细")
public class SupplierInquiryDetailRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 当前报价产品记录ID，一条报价一行。
     */
    @ApiModelProperty("当前报价产品记录ID，一条报价一行")
    private Long id;

    /**
     * 采购询价单ID。
     */
    @ApiModelProperty("采购询价单ID")
    private Long inquiryId;

    /**
     * 采购询价单编号。
     */
    @ApiModelProperty("采购询价单编号")
    private String sheetCode;

    /**
     * 采购询价日期，东八区 yyyy-MM-dd。
     */
    @ApiModelProperty("采购询价日期，东八区 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    /**
     * 原询价产品卡片ID，推荐产品返回其所属原产品卡片ID。
     */
    @ApiModelProperty("原询价产品卡片ID，推荐产品返回其所属原产品卡片ID")
    private Long inquiryProductId;

    /**
     * 报价关联产品行ID，普通产品为原卡片ID，推荐产品为推荐行ID。
     */
    @ApiModelProperty("报价关联产品行ID，普通产品为原卡片ID，推荐产品为推荐行ID")
    private Long pdInfoId;

    /**
     * 报价产品类型，0普通询价产品、1推荐产品。
     */
    @ApiModelProperty("报价产品类型，0普通询价产品、1推荐产品")
    private Integer spuPdType;

    /**
     * 普通或推荐产品卡片保存的产品档案ID，未建档为空或0。
     */
    @ApiModelProperty("普通或推荐产品卡片保存的产品档案ID，未建档为空或0")
    private Long pdId;

    /**
     * 当前报价关联的SKU产品ID，未关联为空。
     */
    @ApiModelProperty("当前报价关联的SKU产品ID，未关联为空")
    private Long skuPdId;

    /**
     * 当前报价关联的SKU产品编码，未关联为空。
     */
    @ApiModelProperty("当前报价关联的SKU产品编码，未关联为空")
    private String skuPdCode;

    /**
     * 已建档取当前产品档案编码，未建档取询价产品卡片编码。
     */
    @ApiModelProperty("已建档取当前产品档案编码，未建档取询价产品卡片编码")
    private String pdCode;

    /**
     * 已建档取当前产品档案名称，未建档取询价产品卡片名称。
     */
    @ApiModelProperty("已建档取当前产品档案名称，未建档取询价产品卡片名称")
    private String pdName;

    /**
     * 已建档取当前产品档案规格，未建档取询价产品卡片规格，不使用型号替代。
     */
    @ApiModelProperty("已建档取当前产品档案规格，未建档取询价产品卡片规格，不使用型号替代")
    private String specsCnName;

    /**
     * 当前报价对应的产品数量，保留多数量报价。
     */
    @ApiModelProperty("当前报价对应的产品数量，保留多数量报价")
    private BigDecimal pdNumber;

    /**
     * 当前报价计量单位，保留多单位报价。
     */
    @ApiModelProperty("当前报价计量单位，保留多单位报价")
    private String meterUnitName;

    /**
     * 当前报价销售指导价，不乘产品数量。
     */
    @ApiModelProperty("当前报价销售指导价，不乘产品数量")
    private BigDecimal inquiryAmount;

    /**
     * 两条正式转单路径关联的去重销售订单编号，以英文逗号分隔，无关联为空字符串。
     */
    @ApiModelProperty("两条正式转单路径关联的去重销售订单编号，以英文逗号分隔，无关联为空字符串")
    private String convertedSalesOrderNos;

    /**
     * 正式成交路径关联的销售订单，保留类型、ID和编号对应关系，无关联为空列表。
     */
    @ApiModelProperty("正式成交路径关联的销售订单，保留类型、ID和编号对应关系，无关联为空列表")
    private List<SupplierConvertedOrderRespVo> convertedSalesOrders;

    /**
     * 将数据库去重关联结果拼接为英文逗号分隔的编号字符串，空数组转为空字符串。
     *
     * @param json 数据库聚合的销售订单编号JSON数组
     */
    @JsonIgnore
    public void setConvertedSalesOrderNosJson(String json) {
        convertedSalesOrderNos = String.join(",", JSON.parseArray(json, String.class));
    }

    /**
     * 将数据库成交订单JSON转换为类型明确的单据列表，不按编号推断订单身份。
     *
     * @param json 按类型及ID去重的销售订单JSON数组
     */
    @JsonIgnore
    public void setConvertedSalesOrdersJson(String json) {
        convertedSalesOrders = JSON.parseArray(json, SupplierConvertedOrderRespVo.class);
    }
}
