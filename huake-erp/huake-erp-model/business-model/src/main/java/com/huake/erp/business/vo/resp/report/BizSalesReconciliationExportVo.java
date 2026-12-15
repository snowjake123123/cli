package com.huake.erp.business.vo.resp.report;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.convert.BizOrderStatusConverter;
import com.huake.erp.model.base.convert.BizSourceBillTypeConverter;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 业务对账报表反参
 *
 * @author xiaokang
 * @since 2025-03-13
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("销售对账对账报表")
public class BizSalesReconciliationExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 439084597259530949L;

    @ExcelIgnore
    @TableId
    private Long id;

    @ExcelProperty(value = "序号", index = 0)
    @TableField(exist = false)
    private Integer rowIndex;

    @ApiModelProperty(value = "销售单id")
    @ExcelIgnore
    private Long orderId;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ExcelProperty(value = "单据日期", index = 1)
    @DateTimeFormat("yyyy-MM-dd")
    private Date orderDate;

    @ExcelProperty(value = "销售单号", index = 2)
    @ApiModelProperty(value = "销售单号")
    private String orderCode;

    @ApiModelProperty(value = "单据类型 12-内销 13-出口")
    @ExcelProperty(value = "单据类型", index = 3, converter = BizSourceBillTypeConverter.class)
    private Integer orderType;

    @ApiModelProperty(value = "客户名称 ")
    @ExcelProperty(value = "客户名称", index = 4)
    private String customerName;

    @ApiModelProperty(value = "单据状态 -2 关闭中 -1 作废中 2 执行中 3 已完成 4 已关闭")
    @ExcelProperty(value = "单据状态", index = 5, converter = BizOrderStatusConverter.class)
    private Integer orderStatus;


    @ApiModelProperty(value = "订单金额")
    @ExcelProperty(value = "订单金额", index = 6)
    private BigDecimal totalOrderAmount;

    @ExcelIgnore
    @ApiModelProperty(value = "币别Id")
    private Long currencyId;

    @ApiModelProperty(value = "币别名称")
    @ExcelProperty(value = "订单币别", index = 7)
    private String currencyType;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty(value = "本位币金额")
    @ExcelProperty(value = "本位币金额", index = 8)
    private BigDecimal baseCurrencyTotalOrderAmount;

    @ApiModelProperty(value = "制单人名称")
    @ExcelProperty(value = "制单人", index = 9)
    private String preparedName;

    @ApiModelProperty(value = "销售部门名称")
    @ExcelProperty(value = "销售部门", index = 10)
    private String saleDepartment;

    /**
     * ##########################收款信息############################
     */
    @ApiModelProperty("收款状态")
    @ExcelProperty(value = "收款状态", index = 11)
    private String receiptStatusStr;

    @ApiModelProperty(value = "已收款金额")
    @ExcelProperty(value = "已收款金额", index = 12)
    private BigDecimal receivedAmount;

    @ApiModelProperty(value = "到账币别")
    @ExcelProperty(value = "到账币别", index = 13)
    private String receivedAmountCurrencyType;

    @ApiModelProperty(value = "待收款金额")
    @ExcelProperty(value = "待收款金额", index = 14)
    private BigDecimal unReceivedAmount;

    /**
     * ##########################出库信息############################
     */

    @ApiModelProperty("出库状态")
    @ExcelProperty(value = "出库状态", index = 15)
    private String shipmentStatusStr;

//    @ApiModelProperty(value = "出库销售金额")
//    @ExcelProperty(value = "出库销售金额", index = 16)
//    private BigDecimal outboundTotalAmount;

    /**
     * ##########################开票信息############################
     */

    @ApiModelProperty("开票状态")
    @ExcelProperty(value = "开票状态", index = 16)
    private String invoicedStatusStr;

    /**
     * 当前组织本位币金额，导出表头按业务要求不附带币别代码。
     */
    @ApiModelProperty(value = "已开票金额（本位币）")
    @ExcelProperty(value = "已开票金额", index = 17)
    private BigDecimal writtenOffAmount;

    /**
     * 当前组织本位币金额，导出表头按业务要求不附带币别代码。
     */
    @ApiModelProperty(value = "待开票金额（本位币）")
    @ExcelProperty(value = "待开票金额", index = 18)
    private BigDecimal unWrittenOffAmount;
}