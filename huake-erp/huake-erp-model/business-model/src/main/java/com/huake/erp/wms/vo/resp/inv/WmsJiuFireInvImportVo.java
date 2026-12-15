package com.huake.erp.wms.vo.resp.inv;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 久火库存导入
 *
 * @author kimi
 * @since 2024-06-06
 **/
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(value = "WmsJiuFireInvImportVo", description = "久火库存导入")
public class WmsJiuFireInvImportVo extends RowIndex {

    @Serial
    private static final long serialVersionUID = -4329604212752757099L;

    @ExcelProperty(value = "SKU编码*", index = 0)
    @ApiModelProperty(value = "SKU编码")
    private String pdSkuCode;
    @ExcelProperty(value = "仓库*", index = 1)
    @ApiModelProperty(value = "仓库")
    private String warehouseName;
    @ExcelProperty(value = "库存数量*", index = 2)
    @ApiModelProperty(value = "库存数量")
    private String invCountStr;
    @ExcelProperty(value = "入库单价*", index = 3)
    @ApiModelProperty(value = "入库单价")
    private String priceStr;
}

