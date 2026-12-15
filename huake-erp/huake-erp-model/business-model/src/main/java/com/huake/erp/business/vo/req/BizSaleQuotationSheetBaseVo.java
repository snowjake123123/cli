package com.huake.erp.business.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售报价单基本信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价单基本信息实体类（cu）")
public class BizSaleQuotationSheetBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5119015952894170030L;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据状态")
    @NotNull(message = "{NotNull.BizSaleQuotationSheetBaseVo.sheetStatus}")
    private Integer sheetStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("报价类型 0 内销报价， 1 出口报价")
    private Integer quotationType;

    @ApiModelProperty("客户id")
    @NotNull(message = "{NotNull.BizSaleQuotationSheetBaseVo.customerId}")
    private Long customerId;

    @ApiModelProperty("归属客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户订单号")
    private String customerOrderNumber;

    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系人电话")
    private String contactNum;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("报价单位")
    private String quotationUnit;

    @ApiModelProperty("报价部门id")
    private Long quotationDeptId;

    @ApiModelProperty("报价部门名称")
    private String quotationDeptName;

    @ApiModelProperty("报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty("结算方式id")
    private Long clearingFormId;

    @ApiModelProperty("结算方式名称")
    private String clearingFormName;

    @ApiModelProperty("结算方式英文名称")
    private String clearingFormEnName;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @ApiModelProperty("贸易术语id")
    private Long tradTermId;

    @ApiModelProperty("贸易术语名称")
    private String tradTermName;

    @ApiModelProperty("运输方式id")
    private Long shippingTypeId;

    @ApiModelProperty("运输方式名称")
    private String shippingTypeName;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("交货日期类型;0:指定日期 1:预付款到账 2:尾款到账")
    private Integer deliveryDateType;

    @ApiModelProperty("交货日期偏移天数")
    private Integer deliveryDay;

    @ApiModelProperty("原产国Id")
    private Long sourceCountryId;

    @ApiModelProperty("原产国")
    private String sourceCountry;

    @ApiModelProperty("原产地")
    private String sourceArea;

    @ApiModelProperty("目的国")
    private String destinationCountry;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

    @ApiModelProperty("装运港口id")
    private Long shippingPortId;

    @ApiModelProperty("装运港口名称")
    private String shippingPortName;

    @ApiModelProperty("目的港口id")
    private Long unloadingPortId;

    @ApiModelProperty("目的港口名称")
    private String unloadingPortName;

    @ApiModelProperty("打印模板")
    private Long printTemplate;

    @ApiModelProperty("打印模板")
    private String printTemplateName;

    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty("产品金额合计")
    private BigDecimal totalProductAmount;

    @ApiModelProperty("费用金额合计")
    private BigDecimal totalExpensesAmount;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("协作人ID")
    private Long cooperationBy;

    @ApiModelProperty("询价人id(制单人id)")
    private Long preparedBy;

    @ApiModelProperty("询价人名称(制单人名称)")
    private String preparedName;
}
