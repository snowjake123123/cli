package com.huake.erp.wms.vo.resp.inv;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 库存导入
 *
 * @author wangkai
 * @since 2023-09-14
 */
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(value = "WmsInvImportVo", description = "库存导入")
public class WmsInvImportVo extends RowIndex {

    @Serial
    private static final long serialVersionUID = -4329604212752757099L;

    @ExcelProperty(value = "产品编码", index = 0)
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ExcelProperty(value = "仓库名", index = 1)
    @ApiModelProperty(value = "仓库名称")
    private String warehouseName;

    @ExcelProperty(value = "库存数量", index = 12)
    @ApiModelProperty(value = "库存总数")
    private String invCount;
}

