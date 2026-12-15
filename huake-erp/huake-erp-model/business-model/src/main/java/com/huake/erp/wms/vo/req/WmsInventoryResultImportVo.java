package com.huake.erp.wms.vo.req;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;


/**
 * 库存盘点结果导入vo
 *
 * @author kimi
 * @since 2024-05-10
 **/
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsInventoryResultImportVo", description = "库存盘点结果导入信息")
public class WmsInventoryResultImportVo extends RowIndex implements Serializable {

    @Serial
    private static final long serialVersionUID = -3038555269886253274L;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    @ExcelProperty(value = "产品编码", index = 0)
    @NotBlank(message = "{NotBlank.WmsInventoryResultImportVo.pdCode}")
    private String pdCode;
    /**
     * 产品sku编码
     */
    @ApiModelProperty("产品sku编码")
    @ExcelProperty(value = "产品sku编码", index = 1)
    @NotBlank(message = "{NotBlank.WmsInventoryResultImportVo.skuPdCode}")
    private String skuPdCode;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    @ExcelProperty(value = "仓库名", index = 2)
    @NotBlank(message = "{NotBlank.WmsInventoryResultImportVo.warehouseName}")
    private String warehouseName;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    @ExcelProperty(value = "中文名", index = 3)
    @NotBlank(message = "{NotBlank.WmsInventoryResultImportVo.pdCnName}")
    private String pdCnName;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    @ExcelProperty(value = "中文型号", index = 4)
    private String pdCnModel;

    @ApiModelProperty("仓位编码")
    @ExcelProperty(value = "仓位", index = 5)
    @NotBlank(message = "{NotBlank.WmsInventoryResultImportVo.positionCode}")
    private String positionCode;

    @ApiModelProperty("系统批次号")
    @ExcelProperty(value = "系统批次号", index = 6)
    private String systemBatchNo;

    @ApiModelProperty("外部批次号")
    @ExcelProperty(value = "外部批次号", index = 7)
    private String externalBatchNo;

    @ApiModelProperty("批次来源类型，导出模板为国际化名称，兼容历史模板的数字编码")
    @ExcelProperty(value = "批次来源类型", index = 8)
    private String batchSourceType;

    @ApiModelProperty("账面数量")
    @ExcelProperty(value = "账面数量", index = 9)
    private BigDecimal bookAmount;

    @ApiModelProperty("盘点数量")
    @ExcelProperty(value = "盘点数量", index = 10)
    @Min(value = 0, message = "{Min.WmsInventoryResultImportVo.checkAmount}")
    @Max(value = 1000000000000L, message = "{Max.WmsInventoryResultImportVo.checkAmount}")
    private BigDecimal checkAmount;
    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    @ExcelProperty(value = "计量单位", index = 11)
    @NotBlank(message = "{NotBlank.WmsInventoryResultImportVo.meterUnitName}")
    private String meterUnitName;
    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    @ExcelProperty(value = "中文规格", index = 12)
    private String specsCnName;

    @ApiModelProperty("备注")
    @ExcelProperty(value = "备注", index = 13)
    private String remark;
}
