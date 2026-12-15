package com.huake.erp.business.vo.resp.report;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.format.DateTimeFormat;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.convert.BizDeclareCustomsConverter;
import com.huake.erp.business.convert.BizOrderStatusConverter;
import com.huake.erp.model.base.annotation.CellMergeField;
import com.huake.erp.model.base.convert.BizOrderFullReceiptConverter;
import com.huake.erp.model.base.convert.BizSaleTypeConverter;
import com.huake.erp.model.base.convert.BizSourceBillTypeConverter;
import com.huake.erp.model.base.convert.BooleanEnumConverter;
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
@ApiModel("业务对账报表")
@TableName("biz_sale_reconciliation")
public class BizSaleReconciliationExportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 439084597259530949L;

    @ExcelIgnore
    @TableId
    private Long id;

    @ExcelProperty(value = "行号", index = 0)
    @CellMergeField(index = 0, mergeKey = 0)
    @TableField(exist = false)
    private Integer rowIndex;

    @ApiModelProperty(value = "销售单id")
    @ExcelIgnore
    private Long saleOrderId;

    @ExcelProperty(value = "销售单号", index = 1)
    @ApiModelProperty(value = "销售单号")
    @CellMergeField(index = 1, mergeKey = 0)
    private String saleOrderCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ExcelProperty(value = "单据日期", index = 2)
    @DateTimeFormat("yyyy-MM-dd")
    @CellMergeField(index = 2, mergeKey = 0)
    private Date saleOrderDate;

    @ApiModelProperty(value = "单据状态 -2 关闭中 -1 作废中 2 执行中 3 已完成 4 已关闭")
    @ExcelProperty(value = "单据状态", index = 3, converter = BizOrderStatusConverter.class)
    @CellMergeField(index = 3, mergeKey = 0)
    private Integer saleOrderStatus;

    @ApiModelProperty(value = "单据类型 12-内销 13-出口")
    @ExcelProperty(value = "单据类型", index = 4, converter = BizSourceBillTypeConverter.class)
    @CellMergeField(index = 4, mergeKey = 0)
    private Integer orderType;

    @ApiModelProperty(value = "销售类型：1 样品订单 2 新签订单 3 复购订单 4 赠品订单")
    @ExcelProperty(value = "销售类型", index = 5, converter = BizSaleTypeConverter.class)
    @CellMergeField(index = 5, mergeKey = 0)
    private Integer saleType;

    @ExcelIgnore
    @ApiModelProperty(value = "币别Id")
    private Long currencyId;

    @ApiModelProperty(value = "币别名称")
    @ExcelProperty(value = "币别", index = 6)
    @CellMergeField(index = 6, mergeKey = 0)
    private String currencyName;

    @ApiModelProperty(value = "订单金额")
    @ExcelProperty(value = "订单金额", index = 7)
    @CellMergeField(index = 7, mergeKey = 0)
    private BigDecimal totalOrderAmount;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty(value = "本位币金额")
    @ExcelProperty(value = "本位币金额", index = 8)
    @CellMergeField(index = 8, mergeKey = 0)
    private BigDecimal baseCurrencyTotalAmount;

    @ApiModelProperty(value = "订单制单人")
    @ExcelIgnore
    private Long createBy;

    @ApiModelProperty(value = "订单制单人名称")
    @CellMergeField(index = 9, mergeKey = 0)
    @ExcelProperty(value = "制单人", index = 9)
    private String createName;

    @ApiModelProperty(value = "销售部门id")
    @ExcelIgnore
    private Long deptId;

    @ApiModelProperty(value = "销售部门名称")
    @ExcelProperty(value = "销售部门", index = 10)
    @CellMergeField(index = 10, mergeKey = 0)
    private String deptName;

    @ApiModelProperty(value = "是否报关 0 否 1 是 2 空")
    @ExcelProperty(value = "是否报关", index = 11, converter = BizDeclareCustomsConverter.class)
    @CellMergeField(index = 11, mergeKey = 0)
    private Integer declareCustoms;

    @ApiModelProperty(value = "是否含税 0 否 1 是")
    @ExcelProperty(value = "是否含税", index = 12, converter = BooleanEnumConverter.class)
    @CellMergeField(index = 12, mergeKey = 0)
    private Boolean tax;

    /**
     * ##########################收款信息############################
     */
    @ApiModelProperty("收款认领单id")
    @ExcelIgnore
    private Long orderId;

    @ApiModelProperty("到账日期")
    @DateTimeFormat("yyyy-MM-dd")
    @ExcelProperty(value = "到账日期", index = 13)
    @CellMergeField(index = 13, mergeKey = {0, 13})
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("收款认领单编号")
    @ExcelProperty(value = "收款单号", index = 14)
    @CellMergeField(index = 14, mergeKey = {0, 13})
    private String orderCode;

    @ApiModelProperty("到账类型 1-全款 2-非全款")
    @ExcelProperty(value = "到账类型", index = 15, converter = BizOrderFullReceiptConverter.class)
    @CellMergeField(index = 15, mergeKey = {0, 13})
    private Integer isFullReceipt;

    @ApiModelProperty("收款账户id")
    @ExcelIgnore
    private Long receiptAccountId;

    @ApiModelProperty("收款账户")
    @ExcelProperty(value = "收款账户", index = 16)
    @CellMergeField(index = 16, mergeKey = {0, 13})
    private String receiptAccountName;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty("结汇金额（本位币）")
    @ExcelProperty(value = "结汇金额（本位币）", index = 17)
    @CellMergeField(index = 17, mergeKey = {0, 13})
    private BigDecimal exchangeSettlementAmount;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty("结汇总额（本位币）")
    @ExcelProperty(value = "结汇总额（本位币）", index = 18)
    @CellMergeField(index = 18, mergeKey = 0)
    private BigDecimal totalExchangeSettlementAmount;

    @ApiModelProperty("认领人id")
    @ExcelIgnore
    private Long claimantId;

    @ApiModelProperty("认领人姓名")
    @CellMergeField(index = 19, mergeKey = {0, 13})
    @ExcelProperty(value = "认领人", index = 19)
    private String claimantName;

    /**
     * ##########################供货信息############################
     */
    @ApiModelProperty("供货单id")
    @ExcelIgnore
    private Long supplyOrderId;

    @ApiModelProperty("供货单号")
    @ExcelProperty(value = "供货单号", index = 20)
    @CellMergeField(index = 20, mergeKey = {0, 13, 20})
    private String supplyOrderCode;

    /**
     * 供货类型内部编码：3采购、7生产、9销售出库单、11/14/21入库单，仅供持久化及导出文字转换。
     */
    @ExcelIgnore
    private Integer supplyOrderType;

    @ApiModelProperty("供货类型 3-采购 7-生产 69-库存")
    @ExcelProperty(value = "供货类型", index = 21)
    @CellMergeField(index = 21, mergeKey = {0, 13, 20})
    private String supplyOrderName;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty("供货金额（本位币）")
    @ExcelProperty(value = "供货金额（本位币）", index = 22)
    @CellMergeField(index = 22, mergeKey = {0, 13, 20})
    private BigDecimal supplyOrderAmount;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty("供货总额（本位币）")
    @ExcelProperty(value = "供货总额（本位币）", index = 23)
    @CellMergeField(index = 23, mergeKey = 0)
    private BigDecimal totalSupplyOrderAmount;

    /**
     * ##########################费用信息############################
     */
    @ApiModelProperty("费用单id")
    @ExcelIgnore
    private Long expenseOrderId;

    @ApiModelProperty("费用单号")
    @ExcelProperty(value = "费用单号", index = 24)
    @CellMergeField(index = 24, mergeKey = {0, 13, 20, 24})
    private String expenseOrderCode;

    @ApiModelProperty("费用单据类型 24-物流结算单")
    @ExcelProperty(value = "单据类型", index = 25, converter = BizSourceBillTypeConverter.class)
    @CellMergeField(index = 25, mergeKey = {0, 13, 20, 24})
    private Integer expenseOrderType;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty("费用金额（本位币）")
    @ExcelProperty(value = "费用金额（本位币）", index = 26)
    @CellMergeField(index = 26, mergeKey = {0, 13, 20, 24})
    private BigDecimal expenseOrderAmount;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty("费用总额（本位币）")
    @ExcelProperty(value = "费用总额（本位币）", index = 27)
    @CellMergeField(index = 27, mergeKey = 0)
    private BigDecimal totalExpenseOrderAmount;

    /**
     * 当前组织本位币金额，导出表头显示实际币别代码。
     */
    @ApiModelProperty(value = "毛利润（本位币）")
    @ExcelProperty(value = "毛利润（本位币）", index = 28)
    @CellMergeField(index = 28, mergeKey = 0)
    private BigDecimal grossProfit;

    @ApiModelProperty(value = "毛利率")
    @ExcelProperty(value = "毛利率", index = 29)
    @CellMergeField(index = 29, mergeKey = 0)
    private String grossProfitRate = "0";

    @ApiModelProperty(value = "组织ID")
    @ExcelIgnore
    private Long orgId;

    @ApiModelProperty(value = "租户ID")
    @ExcelIgnore
    private Long tenantId;

    @ApiModelProperty(value = "订单创建时间")
    @ExcelIgnore
    private Date createTime;

    @ApiModelProperty(value = "数据更新时间")
    @ExcelIgnore
    private Date updateTime;

    public BizSaleReconciliationExportVo(Long id) {
        this.id = id;
    }
}