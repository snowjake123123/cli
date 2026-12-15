package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 报关合同产品信息表(WmsDeclarationContractProduct)实体类
 *
 * @author jiangzc
 * @since 2023-05-26
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "wms_declaration_contract_product")
@ApiModel(value = "WmsDeclarationContractProduct", description = "报关合同产品信息表-实体类")
public class WmsDeclarationContractProduct implements Serializable {

    @Serial
    private static final long serialVersionUID = -59218537087926895L;
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 合同id
     */
    @ApiModelProperty("合同id")
    private Long contractId;
    /**
     * 销售订单id
     */
    @ApiModelProperty("销售订单id")
    private Long sourceSalesOrderId;
    /**
     * 销售订单编码
     */
    @ApiModelProperty("销售订单编码")
    private String sourceSalesOrderCode;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 产品编码
     */
    @ApiModelProperty("产品缩略图")
    @TableField(exist = false)
    private String filePath;
    /**
     * 产品英文名称
     */
    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    /**
     * 产品中文名称
     */
    @ApiModelProperty("产品中文名称")
    private String pdCnName;
    /**
     * 产品英文型号
     */
    @ApiModelProperty("产品英文型号")
    private String pdEnModel;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品英文规格
     */
    @ApiModelProperty("产品英文规格")
    private String specsEnName;
    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    /**
     * 单价
     */
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;
    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 金额
     */
    @ApiModelProperty("金额")
    private BigDecimal orderAmount;
    /**
     * 币别
     */
    @ApiModelProperty(value = "币别名称")
    private String currencyName;
    /**
     * 原产国家id
     */
    @ApiModelProperty("原产国家id")
    private Long originCountryId;
    /**
     * 原产国家
     */
    @ApiModelProperty("原产国家")
    private String originCountry;
    /**
     * 境内货源地
     */
    @ApiModelProperty("境内货源地")
    private String goodsSource;
    /**
     * 合同产品备注
     */
    @ApiModelProperty("合同产品备注")
    private String contractRemark;
    /**
     * 海关编码
     */
    @ApiModelProperty("海关编码")
    private String customsCode;
    /**
     * 征免方式
     */
    @ApiModelProperty("征免方式")
    private String taxExemptionMethod;
    /**
     * 报关单产品备注
     */
    @ApiModelProperty("报关单产品备注")
    private String orderRemark;
    /**
     * 商业发票产品备注
     */
    @ApiModelProperty("商业发票产品备注")
    private String invoiceRemark;
    /**
     * 报关委托书产品备注
     */
    @ApiModelProperty("报关委托书产品备注")
    private String entrustRemark;
    /**
     * 品牌名称
     */
    @ApiModelProperty("品牌中文名称")
    private String brandName;
    /**
     * 品牌名称
     */
    @ApiModelProperty("品牌英文名称")
    private String brandNameEn;
    /**
     * 申报要素产品备注
     */
    @ApiModelProperty("申报要素产品备注")
    private String elementsRemark;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("目的国")
    private String destinationCountry;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

    @ApiModelProperty("品牌类型")
    private Integer brandType;

    @ApiModelProperty("出口享惠情况")
    private Boolean isDiscounts;

    @ApiModelProperty("品牌ID")
    private Long brandId;

}
