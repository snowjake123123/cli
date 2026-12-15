package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("发票信息")
public class FmsOutputInvoiceViewBaseVo implements java.io.Serializable {

    @ApiModelProperty("主键id")
    private Long invoiceId;

    @ApiModelProperty(value = "是否加急：0普通 1加急")
    private Integer isUrgent;

    @ApiModelProperty(value = "异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty("销售订单单据id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单单据编号")
    private String saleOrderCode;

    @ApiModelProperty("销售订单单据编号")
    private Integer saleOrderType;

    @ApiModelProperty("销售订单单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date saleOrderDate;

    @ApiModelProperty("销售订单单据状态")
    private Integer saleOrderStatus;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty("原币兑组织本位币的提交汇率")
    private BigDecimal saleSubmitDateRate;

    @ApiModelProperty("销售订单制单人")
    private String saleOrderCreateName;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("销售订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("销售订单币别")
    private String orderCurrency;

    @ApiModelProperty("已开票金额")
    private BigDecimal invoicedAmount;

    @ApiModelProperty("未开票金额 = 本位币金额-已开票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("关联开票申请")
    private List<RelApplicationVo> invoiceApplications;

    @Setter
    @Getter
    public static class RelApplicationVo {


        @ApiModelProperty("开票申请单id")
        private Long applicationId;

        @ApiModelProperty("开票申请单编码")
        private String applicationCode;
    }
}
