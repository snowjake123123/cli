package com.huake.erp.business.vo.resp;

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
 * 销售报价单列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-09
 */
@Getter
@Setter
@ToString
@ApiModel("销售报价单列表响应实体类")
public class BizSaleQuotationSheetPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3612809491247906074L;

    @ApiModelProperty("报价单id")
    private Long quotationId;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("报价类型")
    private Integer quotationType;

    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("原始客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty("客户名称")
    private String customerName;
    
    @ApiModelProperty("联系人Id")
    private String contactId;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("报价部门名称")
    private String quotationDeptName;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("本位币")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("报价人id")
    private Long preparedBy;

    @ApiModelProperty("报价人姓名")
    private String preparedName;

    @ApiModelProperty("协作人id")
    private Long cooperationBy;

    @ApiModelProperty("协作人姓名")
    private String cooperationName;

    @ApiModelProperty("客户分管人")
    private String customerManager;

    @ApiModelProperty("创建日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;


}
