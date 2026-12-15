package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 外汇到账单列表数据展示
 *
 * @author jiangzc
 * @since 2026-08-03
 */
@Getter
@Setter
@ApiModel("开票申请单列表返回的参数")
public class FmsInvoicingApplicationPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    private Long applicationId;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    @ApiModelProperty(value = "订单冻结状态 0 未冻结1 已冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "单据编号")
    private String code;

    @ApiModelProperty(value = "审核状态编码（flowState原始值，前端做标签样式判断）")
    private Integer flowState;

    @ApiModelProperty(value = "审核状态文本：未提交/审批中/审批通过/审批驳回")
    private String flowStateStr;

    @ApiModelProperty(value = "客户ID")
    private Long customerId;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "发票类型编码")
    private Integer invoiceType;

    @ApiModelProperty(value = "发票类型文本")
    private String invoiceTypeStr;

    @ApiModelProperty(value = "申请总额（申请开票总金额）")
    private BigDecimal totalInvoiceAmount;

    @ApiModelProperty(value = "申请人姓名")
    private String createName;

    @ApiModelProperty(value = "申请部门名称")
    private String deptName;

    @ApiModelProperty(value = "源单类型类型：12 内销订单 /13 出口订单 ")
    private List<Long> sourceOrderTypes;

    @ApiModelProperty(value = "源单编号")
    private List<RelationSaleOrders> relationSaleOrders;

    @Getter
    @Setter
    public static class RelationSaleOrders implements Serializable {

        @ApiModelProperty("销售订单id")
        private Long saleOrderId;

        @ApiModelProperty("销售订单编码")
        private String saleOrderCode;

        @ApiModelProperty("销售订单类型")
        private Integer saleOrderType;
    }

}
