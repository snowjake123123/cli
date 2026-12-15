package com.huake.erp.fms.vo.resp;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 库存对账统计列表
 *
 * @author kimi
 * @since 2024-04-16
 **/
@Data
@ApiModel(value = "FmsInvReconciliationStatisticsListVo", description = "库存对账统计")
public class FmsInvReconciliationStatisticsListVo {
    @ExcelProperty(value = "行号", index = 0)
    private Integer rowIndex;
    @ExcelProperty(value = "SKU编码", index = 1)
    private String pdCode;

    @ApiModelProperty(value = "产品SKUCODE")
    @ExcelProperty(value = "SKU编码", index = 2)
    private String skuPdCode;
    @ExcelIgnore
    private Long skuPdId;
    @ExcelIgnore
    private Long pdId;
    @ExcelProperty(value = "仓库名称", index = 3)
    @ApiModelProperty(value = "仓库名称")
    private String warehouseName;
    @ExcelIgnore
    @ApiModelProperty(value = "仓库id")
    private Long warehouseId;
    @ExcelProperty(value = "中文名称", index = 4)
    @ApiModelProperty(value = "中文名称")
    private String pdCnName;

    @ExcelProperty(value = "中文型号", index = 5)
    @ApiModelProperty(value = "中文型号")
    private String pdCnModel;

    @ExcelProperty(value = "中文规格", index = 6)
    @ApiModelProperty(value = "中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "计量单位名称")
    @ExcelProperty(value = "计量单位", index = 7)
    private String meterUnitName;

    @ApiModelProperty("期初库存")
    @ExcelProperty(value = "期初库存", index = 8)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @ApiModelProperty("期初金额")
    @ExcelProperty(value = "期初金额", index = 9)
    private BigDecimal openingBalanceAmount = BigDecimal.ZERO;
    @ExcelIgnore
    private BigDecimal openingUnitPrice = BigDecimal.ZERO;

    @ApiModelProperty("本期入库")
    @ExcelProperty(value = "本期入库", index = 10)
    private BigDecimal entryBalance = BigDecimal.ZERO;

    @ApiModelProperty("本期入库金额")
    @ExcelProperty(value = "本期入库金额", index = 11)
    private BigDecimal entryAmount = BigDecimal.ZERO;

    @ApiModelProperty("本期出库")
    @ExcelProperty(value = "本期出库", index = 12)
    private BigDecimal outboundBalance = BigDecimal.ZERO;

    @ApiModelProperty("本期出库金额")
    @ExcelProperty(value = "本期出库金额", index = 13)
    private BigDecimal outboundAmount = BigDecimal.ZERO;

    @ApiModelProperty("期末余额(总数)")
    @ExcelProperty(value = "期末余额(总数)", index = 14)
    private BigDecimal closingBalance = BigDecimal.ZERO;

    @ApiModelProperty("期末金额(总金额)")
    @ExcelProperty(value = "期末金额(总金额)", index = 16)
    private BigDecimal closingBalanceAmount = BigDecimal.ZERO;

    @ApiModelProperty("库存单价")
    @ExcelProperty(value = "库存单价", index = 15)
    private BigDecimal invUnitPrice = BigDecimal.ZERO;

    public String groupBySkuPdWhs() {
        return "" + this.skuPdId + this.warehouseId;
    }
}
