package com.huake.erp.business.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售报价单基本信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-08
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("销售报价单基本信息实体类")
@TableName("biz_sale_quotation_sheet")
public class BizSaleQuotationSheetBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = -7752944376872782767L;

    @TableId(value = "quotation_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("报价单id")
    private Long quotationId;

    @TableField("sheet_code")
    @ApiModelProperty("单据编号")
    private String sheetCode;

    @TableField("sheet_time")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date sheetTime;

    @TableField("sheet_status")
    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @TableField("instance_id")
    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField("quotation_type")
    @ApiModelProperty(value = "报价类型", notes = "1 出口报价， 0 内销报价")
    private Integer quotationType;

    @TableField("customer_id")
    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty(value = "原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    @TableField("customer_code")
    @ApiModelProperty("客户编码")
    private String customerCode;

    @TableField("customer_name")
    @ApiModelProperty("客户名称")
    private String customerName;

    @TableField("customer_order_number")
    @ApiModelProperty("客户订单号")
    private String customerOrderNumber;

    @TableField(exist = false)
    @ApiModelProperty("经营地址")
    private String businessAddress;

    @TableField(exist = false)
    @ApiModelProperty("邮政编码")
    private String postCode;

    @TableField("country_name")
    @ApiModelProperty("国家名称")
    private String countryName;

    @TableField("contact_id")
    @ApiModelProperty("联系人id")
    private Long contactId;

    @TableField("contact_name")
    @ApiModelProperty("联系人姓名")
    private String contactName;

    @TableField("contact_num")
    @ApiModelProperty("联系人电话")
    private String contactNum;

    @TableField("currency_id")
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;
    /**
     * 币别符号
     */
    @ApiModelProperty(value = "币别符号")
    @TableField(exist = false)
    private String currencySymbol;

    @TableField(exist = false)
    @ApiModelProperty("币别英文名称")
    private String currencyEnName;

    @TableField("quotation_unit")
    @ApiModelProperty("报价单位")
    private String quotationUnit;

    @TableField(value = "quotation_dept_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("报价部门id")
    private Long quotationDeptId;

    @TableField(value = "quotation_dept_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("报价部门名称")
    private String quotationDeptName;

    @TableField("quotation_validity")
    @ApiModelProperty("报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date quotationValidity;

    @TableField(value = "clearing_form_id", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("结算方式id")
    private Long clearingFormId;

    @TableField(value = "clearing_form_name", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("结算方式名称")
    private String clearingFormName;

    @TableField(value = "clearing_form_en_name", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("结算方式英文名称")
    private String clearingFormEnName;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @TableField("trad_term_id")
    @ApiModelProperty("贸易术语id")
    private Long tradTermId;

    @TableField("trad_term_name")
    @ApiModelProperty("贸易术语名称")
    private String tradTermName;

    @TableField(value = "shipping_type_id", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("运输方式id")
    private Long shippingTypeId;

    @TableField(value = "shipping_type_name", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("运输方式名称")
    private String shippingTypeName;

    @TableField(exist = false)
    @ApiModelProperty("运输方式英文名称")
    private String shippingTypeEnName;

    @TableField("delivery_date")
    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @JSONField(format = "yyyy-MM-dd")
    private Date deliveryDate;

    @ApiModelProperty(value = "交货日期类型;0:指定日期 1:预付款到账 2:尾款到账")
    @TableField("delivery_date_type")
    private Integer deliveryDateType;

    @ApiModelProperty(value = "天数;预付款、尾账到款 有此参数")
    @TableField("delivery_day")
    private Integer deliveryDay;

    @TableField("source_area")
    @ApiModelProperty("原产地")
    private String sourceArea;

    @TableField(value = "shipping_port_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("装运港口id")
    private Long shippingPortId;

    @TableField(value = "shipping_port_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("装运港口名称")
    private String shippingPortName;

    @TableField(exist = false)
    @ApiModelProperty("装运港口英文名称")
    private String shippingPortEnName;

    @TableField(value = "unloading_port_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("目的港口id")
    private Long unloadingPortId;

    @TableField(value = "unloading_port_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("目的港口名称")
    private String unloadingPortName;

    @TableField(exist = false)
    @ApiModelProperty("目的港口英文名称")
    private String unloadingPortEnName;


    @TableField("total_product_amount")
    @ApiModelProperty("产品金额合计")
    private BigDecimal totalProductAmount;

    @TableField("total_expenses_amount")
    @ApiModelProperty("费用金额合计")
    private BigDecimal totalExpensesAmount;

    @TableField("total_order_amount")
    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @TableField("total_order_amount_upper")
    @ApiModelProperty("订单金额大写")
    private String totalOrderAmountInWords;

    @TableField("base_currency_amount")
    @ApiModelProperty("本位币")
    private BigDecimal baseCurrencyAmount;

    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    @TableField("source_order_id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    @TableField("source_order_code")
    private String sourceOrderCode;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("org_id")
    @ApiModelProperty("组织机构id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField(exist = false)
    @ApiModelProperty("创建人英文姓名")
    private String createEnName;

    @TableField(exist = false)
    @ApiModelProperty("创建人工作邮箱")
    private String createEmail;

    @TableField(exist = false)
    @ApiModelProperty("报价人专用邮箱")
    private String createMajorEmail;

    @ApiModelProperty("原产国")
    @TableField(value = "source_country", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    private String sourceCountry;

    @ApiModelProperty("原产国英文名称")
    @TableField(exist = false)
    private String sourceCountryEn;

    @ApiModelProperty("原产国id")
    @TableField(value = "source_country_id", fill = FieldFill.UPDATE, updateStrategy = FieldStrategy.ALWAYS)
    private Long sourceCountryId;

    @ApiModelProperty("目的国")
    @TableField(value = "destination_country", fill = FieldFill.UPDATE)
    private String destinationCountry;

    @ApiModelProperty("目的国英文名称")
    @TableField(exist = false)
    private String destinationCountryEn;

    @ApiModelProperty("目的国id")
    @TableField(value = "destination_country_id", fill = FieldFill.UPDATE)
    private Long destinationCountryId;

    @TableField(exist = false)
    @ApiModelProperty("制单人电子签章")
    private String signature;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty("协作人ID")
    @TableField("cooperation_by")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    @TableField(exist = false)
    private String cooperationName;

    @ApiModelProperty("报价人id(制单人id)")
    @TableField("prepared_by")
    private Long preparedBy;

    @ApiModelProperty("报价人名称(制单人名称)")
    @TableField("prepared_name")
    private String preparedName;
}
