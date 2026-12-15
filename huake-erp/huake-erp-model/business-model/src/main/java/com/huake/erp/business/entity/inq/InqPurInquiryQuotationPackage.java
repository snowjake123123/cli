package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 采购询价单产品报价信息包装信息表(InqPurInquiryQuotationPackage)实体类
 *
 * @author kimi
 * @since 2026-01-09
 */
@Data
@TableName("biz_inq_pur_inquiry_quotation_package")
@ApiModel(value = "InqPurInquiryQuotationPackage对象", description = "采购询价单产品报价信息包装信息表")
public class InqPurInquiryQuotationPackage implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "采购询价单ID")
    private Long purInquiryId;

    @ApiModelProperty(value = "产品报价信息ID")
    private Long quotationPdId;

    @ApiModelProperty(value = "包装方式")
    private String packageModes;

    @ApiModelProperty(value = "包装方式英文")
    private String packageEnModes;

    @ApiModelProperty(value = "净重")
    private BigDecimal netWeight;

    @ApiModelProperty(value = "净重单位")
    private String netWeightUnit;

    @ApiModelProperty(value = "毛重")
    private BigDecimal grossWeight;

    @ApiModelProperty(value = "毛重单位")
    private String grossWeightUnit;

    @ApiModelProperty(value = "包装净重")
    private BigDecimal packageNetWeight;

    @ApiModelProperty(value = "包装净重单位")
    private String packageNetWeightUnit;

    @ApiModelProperty(value = "包装毛重")
    private BigDecimal packageGrossWeight;

    @ApiModelProperty(value = "包装毛重单位")
    private String packageGrossWeightUnit;

    @ApiModelProperty(value = "包装数量")
    private BigDecimal packageCount;

    @ApiModelProperty(value = "产品计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "包装单位")
    private String packageUnit;

    @ApiModelProperty(value = "长")
    private BigDecimal length;

    @ApiModelProperty(value = "宽")
    private BigDecimal width;

    @ApiModelProperty(value = "高")
    private BigDecimal height;

    @ApiModelProperty(value = "体积")
    private BigDecimal volume;

    @ApiModelProperty(value = "长度单位")
    private String lengthUnitName;

    @ApiModelProperty(value = "体积单位")
    private String volumeUnitName;

    @ApiModelProperty(value = "是否是默认打印数据")
    @TableField("is_print_data")
    private Boolean printData;

    @ApiModelProperty(value = "备注")
    private String remarks;

    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "创建者")
    private Long createBy;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "更新者")
    private Long updateBy;

    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
}
