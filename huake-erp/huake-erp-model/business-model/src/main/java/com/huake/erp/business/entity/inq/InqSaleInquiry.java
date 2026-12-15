package com.huake.erp.business.entity.inq;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.annotation.FieldConfig;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;

/**
 * 销售询价表
 *
 * @author heyangyang
 * @since 2026-01-08
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("biz_inq_sale_inquiry")
@ApiModel(value = "InqSaleInquiry对象", description = "销售询价表")
@FieldChangeLog
public class InqSaleInquiry extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 询价单主键id
     */
    @ApiModelProperty(value = "询价单主键id")
    @TableId(value = "inquiry_id", type = IdType.ASSIGN_ID)
    private Long inquiryId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    @TableField("sheet_code")
    private String sheetCode;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @TableField("sheet_time")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    /**
     * 单据状态 0-咨询中 1-已完成
     */
    @ApiModelProperty(value = "单据状态 2-咨询中 3-已完成")
    @TableField("sheet_status")
    @FieldConfig(fieldLabel = "单据状态", fieldLabelI18n = "field.InqSaleInquiry.sheetStatus", fieldType = FieldType.ENUM, enumType = "InquirySheetStatus")
    private Integer sheetStatus;

    /**
     * 完成日期
     */
    @ApiModelProperty(value = "完成日期")
    @TableField("completed_date")
    private Date completedDate;

    /**
     * 报价状态 0-未报价、1-部分报价、2-已报价
     */
    @ApiModelProperty(value = "报价状态 0-未报价、1-部分报价、2-已报价")
    @TableField("quotation_status")
    private Integer quotationStatus;

    /**
     * 询价产品总数量
     */
    @ApiModelProperty(value = "询价产品总数量")
    @TableField("total_product_count")
    private Integer totalProductCount;

    /**
     * 已报价产品数量
     */
    @ApiModelProperty(value = "已报价产品数量")
    @TableField("quoted_product_count")
    private Integer quotedProductCount;

    /**
     * 报价次数
     */
    @ApiModelProperty(value = "报价次数")
    @TableField("quoted_count")
    private Integer quotedCount;

    /**
     * 采购询价id
     */
    @ApiModelProperty(value = "采购询价id")
    @TableField("pur_inquiry_id")
    private Long purInquiryId;

    /**
     * 采购询价code
     */
    @ApiModelProperty(value = "采购询价code")
    @TableField("pur_inquiry_code")
    private String purInquiryCode;

    /**
     * 报价有效期
     */
    @ApiModelProperty(value = "报价有效期")
    @TableField("quotation_validity")
    @FieldConfig(fieldLabel = "报价有效期", fieldLabelI18n = "field.InqSaleInquiry.quotationValidity", fieldType = FieldType.DATE)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @TableField("customer_id")
    private Long customerId;

    /**
     * 原始客户id
     */
    @ApiModelProperty(value = "原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称")
    @TableField("customer_name")
    @NotBlank(message = "NotBlank.InqSaleInquiry.customerName")
    @FieldConfig(fieldLabel = "客户名称", fieldLabelI18n = "field.InqSaleInquiry.customerName")
    private String customerName;

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    @TableField("customer_code")
    private String customerCode;

    /**
     * 成交状态(字典值 sys_dict_data)
     */
    @ApiModelProperty(value = "成交状态(字典值 sys_dict_data)")
    @TableField("deal_status")
    private String dealStatus;

    /**
     * 所属国家id
     */
    @ApiModelProperty(value = "所属国家id")
    @TableField("country_id")
    private Integer countryId;

    /**
     * 所属国家名称
     */
    @ApiModelProperty(value = "所属国家名称")
    @TableField("country_name")
    private String countryName;

    /**
     * 结汇方式id
     */
    @ApiModelProperty(value = "结汇方式id")
    @TableField("settlement_method_id")
    private Long settlementMethodId;

    /**
     * 结汇方式简写
     */
    @ApiModelProperty(value = "结汇方式简写")
    @TableField("abbreviation")
    private String abbreviation;

    /**
     * 结汇方式中文名称
     */
    @ApiModelProperty(value = "结汇方式中文名称")
    @TableField("settlement_method_cn_name")
    @FieldConfig(fieldLabel = "结汇方式", fieldLabelI18n = "field.InqSaleInquiry.settlementMethodCnName")
    private String settlementMethodCnName;

    /**
     * 币别Id
     */
    @ApiModelProperty(value = "币别Id")
    @TableField("currency_id")
    private Long currencyId;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    @TableField("currency_name")
    private String currencyName;

    /**
     * 交货日期类型;0:指定日期 1:预付款到账 2:尾款到账
     */
    @ApiModelProperty(value = "交货日期类型;0:指定日期 1:预付款到账 2:尾款到账")
    @TableField("delivery_date_type")
    @FieldConfig(fieldLabel = "交货日期类型", fieldLabelI18n = "field.InqSaleInquiry.deliveryDateType", fieldType = FieldType.ENUM, enumType = "DeliveryDateType")
    private Integer deliveryDateType;

    /**
     * 交货日期;指定日期有此参数
     */
    @ApiModelProperty(value = "交货日期;指定日期有此参数")
    @TableField("delivery_date")
    @FieldConfig(fieldLabel = "交货日期", fieldLabelI18n = "field.InqSaleInquiry.deliveryDate", fieldType = FieldType.DATE)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    /**
     * 天数;预付款、尾账到款 有此参数
     */
    @ApiModelProperty(value = "天数;预付款、尾账到款 有此参数")
    @TableField("delivery_day")
    @FieldConfig(fieldLabel = "交货天数", fieldLabelI18n = "field.InqSaleInquiry.deliveryDay", fieldType = FieldType.NUMBER)
    private Integer deliveryDay;

    /**
     * 组织结构id
     */
    @ApiModelProperty(value = "组织结构id")
    @TableField("org_id")
    private Long orgId;

    /**
     * 询价人id(制单人id)
     */
    @ApiModelProperty(value = "询价人id(制单人id)")
    @TableField("prepared_by")
    @NotNull(message = "{NotNull.InqSaleInquiry.preparedBy}")
    private Long preparedBy;
    /**
     * 聊天群组id
     */
    @ApiModelProperty(value = "聊天群组id")
    @TableField(exist = false)
    private Long chatGroupId;

    /**
     * 询价人名称(制单人名称)
     */
    @ApiModelProperty(value = "询价人名称(制单人名称)")
    @TableField("prepared_name")
    @FieldConfig(fieldLabel = "询价人", fieldLabelI18n = "field.InqSaleInquiry.preparedName")
    private String preparedName;

    @ApiModelProperty(value = "来源 1 新建 2 迁移")
    private Integer source;

    @ApiModelProperty(value = "删除标志")
    private Integer deleteFlag;
}
