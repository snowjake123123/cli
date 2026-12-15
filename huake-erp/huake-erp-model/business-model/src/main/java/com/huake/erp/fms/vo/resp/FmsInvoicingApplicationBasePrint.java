package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 开票申请单
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Data
public class FmsInvoicingApplicationBasePrint implements Serializable {


    @ApiModelProperty(value = "主键id")
    private Long applicationId;

    @ApiModelProperty(value = "单据编号")
    @TableField("code")
    private String code;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    @ApiModelProperty(value = "审核状态： 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private Integer flowState;

    @ApiModelProperty(value = "发票类型 FmsInvoiceTypeEnum :")
    private Integer invoiceType;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "申请部门名称")
    private String deptName;

    @ApiModelProperty(value = "申请开票总额（各订单卡片申请开票金额之和）")
    private BigDecimal totalInvoiceAmount;

    @ApiModelProperty(value = "申请备注")
    private String remark;

    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;


}
