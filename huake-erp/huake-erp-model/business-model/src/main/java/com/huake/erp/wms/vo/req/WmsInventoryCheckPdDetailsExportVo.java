package com.huake.erp.wms.vo.req;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.model.base.annotation.CellMergeField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存盘点单产品盘点详情导出vo
 *
 * @author kimi
 * @since 2024-05-10
 **/
@Getter
@Setter
@ApiModel("库存盘点单产品盘点详情导出vo")
public class WmsInventoryCheckPdDetailsExportVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3038555269886253274L;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    @ExcelProperty(value = "产品编码", index = 0)
    @CellMergeField(index = 0, mergeKey = 0)
    private String pdCode;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品sku编码")
    @ExcelProperty(value = "产品sku编码", index = 1)
    @CellMergeField(index = 1, mergeKey = 0)
    private String skuPdCode;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    @ExcelProperty(value = "仓库名称", index = 2)
    @CellMergeField(index = 2, mergeKey = 0)
    private String warehouseName;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    @ExcelProperty(value = "产品名称", index = 3)
    @CellMergeField(index = 3, mergeKey = 0)
    private String pdCnName;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    @ExcelProperty(value = "产品中文型号", index = 4)
    @CellMergeField(index = 4, mergeKey = 0)
    private String pdCnModel;

    @ApiModelProperty("仓位编码")
    @ExcelProperty(value = "仓位编码", index = 5)
    @CellMergeField(index = 5, mergeKey = 0)
    private String positionCode;

    @ApiModelProperty("系统批次号")
    @ExcelProperty(value = "系统批次号", index = 6)
    private String systemBatchNo;

    @ApiModelProperty("外部批次号")
    @ExcelProperty(value = "外部批次号", index = 7)
    private String externalBatchNo;

    @ApiModelProperty("批次来源类型名称，按类型编码翻译的国际化文案")
    @ExcelProperty(value = "批次来源类型", index = 8)
    private String batchSourceType;

    @ApiModelProperty("账面数量")
    @ExcelProperty(value = "账面数量", index = 9)
    private String bookAmount;

    @ApiModelProperty("盘点数量")
    @ExcelProperty(value = "盘点数量", index = 10)
    private String checkAmount;
    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    @ExcelProperty(value = "计量单位名称", index = 11)
    @CellMergeField(index = 11, mergeKey = 0)
    private String meterUnitName;
    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    @ExcelProperty(value = "产品中文规格", index = 12)
    @CellMergeField(index = 12, mergeKey = 0)
    private String specsCnName;

    @ApiModelProperty("备注")
    @ExcelProperty(value = "备注", index = 13)
    private String remark;
}
