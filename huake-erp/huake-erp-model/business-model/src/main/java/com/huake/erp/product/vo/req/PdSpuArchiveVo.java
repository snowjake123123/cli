package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 产品档案是否建档
 *
 * @author xiaokang
 * @since 2025-02-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "PdSpuArchiveVo", description = "产品档案是否建档-vo")
public class PdSpuArchiveVo {

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "产品英文规格")
    private String specsEnName;

    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "计量单位中文名称")
    private String meterUnitName;

    @ApiModelProperty("缩略图")
    private String pdMainPath;

    public String getUniqueKey() {
        return pdCnName + "_" + specsCnName + "_" + pdCnModel + "_" + meterUnitName;
    }
}

