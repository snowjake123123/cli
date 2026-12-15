package com.huake.erp.fms.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.model.base.annotation.CellMergeField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 出库对账统计
 *
 * @author kimi
 * @since 2024-04-16
 **/
@Data
@ApiModel(value = "FmsOutboundReconciliationStatisticsListVo", description = "出库对账统计")
public class FmsOutboundReconciliationStatisticsListVo {
    @ExcelProperty(value = "行号", index = 0)
    @CellMergeField(index = 0, mergeKey = 0)
    private Integer rowIndex;
    @ExcelIgnore
    @ApiModelProperty(value = "销售单id")
    private Long saleId;
    @ExcelProperty(value = "销售单号", index = 1)
    @ApiModelProperty(value = "销售单号")
    @CellMergeField(index = 1, mergeKey = 0)
    private String saleCode;
    @ExcelProperty(value = "销售订单类型", index = 2)
    @ApiModelProperty(value = "销售订单类型")
    @CellMergeField(index = 2, mergeKey = 0)
    private String saleTypeStr;
    @ExcelProperty(value = "销售金额（外币）", index = 3)
    @ApiModelProperty(value = "销售订单（外币）")
    @CellMergeField(index = 3, mergeKey = 0)
    private String saleForeignAmountStr;
    @ExcelIgnore
    private BigDecimal saleForeignAmount;
    /**
     * 销售订单已保存的组织本位币金额，导出表头显示实际币别代码。
     */
    @ExcelProperty(value = "销售金额（本位币）", index = 4)
    @ApiModelProperty(value = "销售金额（本位币）")
    @CellMergeField(index = 4, mergeKey = 0)
    private BigDecimal saleRmbAmount;

    @ApiModelProperty("币别")
    @ExcelIgnore
    private String currencyName;

    @ApiModelProperty("销售负责人")
    @ExcelIgnore
    private String saleManager;
    @ExcelIgnore
    private Long pdId;
    @ExcelProperty(value = "产品编码", index = 5)
    @CellMergeField(index = 5, mergeKey = {0, 5})
    private String pdCode;
    @ExcelProperty(value = "中文名称", index = 6)
    @ApiModelProperty(value = "中文名称")
    @CellMergeField(index = 6, mergeKey = {0, 5})
    private String pdCnName;
    @ExcelProperty(value = "产品数量", index = 7)
    @ApiModelProperty(value = "产品数量")
    @CellMergeField(index = 7, mergeKey = {0, 5})
    private BigDecimal pdCount;
    @ExcelProperty(value = "产品单价", index = 8)
    @ApiModelProperty(value = "产品单价")
    @CellMergeField(index = 8, mergeKey = {0, 5})
    private BigDecimal pdUnitPrice;
    @ExcelIgnore
    @ApiModelProperty(value = "供货单id")
    private Long supplyId;
    @ExcelProperty(value = "供货单号", index = 9)
    @ApiModelProperty(value = "供货单号")
    @CellMergeField(index = 9, mergeKey = {0, 5, 9})
    private String supplyCode;
    @ExcelProperty(value = "供货单类型", index = 10)
    @ApiModelProperty(value = "供货单类型")
    @CellMergeField(index = 10, mergeKey = {0, 5, 9})
    private String supplyTypeStr;
    @ExcelIgnore
    @ApiModelProperty(value = "供货单类型")
    private Integer supplyType;
    @ExcelProperty(value = "供货数量", index = 11)
    @ApiModelProperty(value = "供货数量")
    @CellMergeField(index = 11, mergeKey = {0, 5, 9})
    private BigDecimal supplyCount;
    @ExcelProperty(value = "供货单价", index = 12)
    @ApiModelProperty(value = "供货单价")
    @CellMergeField(index = 12, mergeKey = {0, 5, 9})
    private BigDecimal supplyUnitPrice;
    @ExcelProperty(value = "供货金额成本", index = 13)
    @CellMergeField(index = 13, mergeKey = {0, 5, 9})
    @ApiModelProperty(value = "供货金额成本")
    private BigDecimal supplyAmount;

    @ApiModelProperty(value = "出库单id")
    @ExcelIgnore
    private Long outboundId;

    @ApiModelProperty(value = "出库单编号")
    @ExcelProperty(value = "出库单编号", index = 14)
    @CellMergeField(index = 14, mergeKey = {0, 5, 14})
    private String outboundCode;

    @ApiModelProperty(value = "出库单价")
    @ExcelProperty(value = "出库单价", index = 15)
    @CellMergeField(index = 15, mergeKey = {0, 5, 14})
    private BigDecimal outboundUnitPrice;

    @ApiModelProperty(value = "出库数量")
    @ExcelProperty(value = "出库数量", index = 17)
    @CellMergeField(index = 17, mergeKey = {0, 5, 14})
    private BigDecimal outboundCount;

    @ApiModelProperty(value = "出库成本")
    @ExcelProperty(value = "出库成本", index = 16)
    @CellMergeField(index = 16, mergeKey = {0, 5, 14})
    private BigDecimal outboundCost;


    public String groupBySalePd() {
        return "" + saleId + pdId;
    }
}
