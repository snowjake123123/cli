package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-01-30
 */
@Getter
@Setter
@ApiModel(value = "AppWmsOutQualityInspectionProductEditVo", description = "手机端-出库检验单产品编辑数据")
public class AppWmsOutQualityInspectionProductEditVo {

    @ApiModelProperty(value = "检验单产品主键id")
    @NotNull(message = "{NotNull.AppWmsOutQualityInspectionProductEditVo.id}")
    private Long id;

    @ApiModelProperty(value = "出库检验单id")
    @NotNull(message = "{NotNull.AppWmsOutQualityInspectionProductEditVo.inspectionId}")
    private Long inspectionId;

    @ApiModelProperty("产品编号")
    private String pdCode;

    @ApiModelProperty("产品缩略图")
    private String pdImg;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品型号")
    private String pdCnModel;

    @ApiModelProperty(value = "出库检验方式  0 全检 1 抽检 2-免检")
    private Integer outWarehouseType;

    @ApiModelProperty(value = "SKU明细列表")
    private List<AppWmsOutQualityInspectionProductSkuEditVo> skuList;

}
