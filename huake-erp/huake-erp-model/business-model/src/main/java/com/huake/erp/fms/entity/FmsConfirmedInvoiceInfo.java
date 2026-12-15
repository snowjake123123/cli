package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 已确认发票信息(FmsConfirmedInvoiceInfo)实体类
 *
 * @author jiangzc
 * @since 2023-12-09
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_confirmed_invoice_info")
@ApiModel(value = "FmsConfirmedInvoiceInfo", description = "已确认发票信息")
public class FmsConfirmedInvoiceInfo {
    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @NotNull(message = "{NotNull.FmsConfirmedInvoiceInfo.invoiceType}")
    @ApiModelProperty("相关发票单据类型")
    private Integer invoiceType;

    @ApiModelProperty("发票来源 0 增值税发票管理系统 1 电子发票服务平台")
    private Integer billType;

    /**
     * 发票代码
     */
    @ApiModelProperty("发票代码")
    private String invoiceCode;
    /**
     * 发票号码
     */
    @ApiModelProperty("发票号码")
    private String invoiceNum;
    /**
     * 开票日期
     */
    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("合计金额")
    private BigDecimal invoiceAmount;

    @ApiModelProperty(value = "是否含税", notes = "0否 1 是")
    private Boolean isTax;

    @ApiModelProperty(value = "含税金额")
    private BigDecimal totalAmount;
    /**
     * 发票校验码
     */
    @ApiModelProperty("发票校验码")
    private String invoiceCheckCode;

    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;

    @ApiModelProperty(value = "是否可以做为模板", notes = "0否 1 是")
    private Boolean isTemplate;
    /**
     * 租户id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;

}
