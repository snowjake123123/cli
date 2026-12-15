package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 出库检验单产品信息保存
 *
 * @author heyangyang
 * @since 2023-04-27
 */
@Getter
@Setter
@ApiModel(value = "WmsOutQualityInspectionProductEditVo", description = "出库检验单产品信息保存")
public class WmsOutQualityInspectionProductEditVo implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @NotNull(message = "{NotNull.WmsOutQualityInspectionProductEditVo.id}")
    private Long id;

    /**
     * 出库检验方式  0 全检 1 抽检 2-免检
     */
    @ApiModelProperty(value = "出库检验方式  0 全检 1 抽检 2-免检")
    private Integer outWarehouseType;

    /**
     * 检验结果0-未检验 1-部分合格 2-不合格 3-合格
     */
    @ApiModelProperty(value = "检验结果0-未检验 1-部分合格 2-不合格 3-合格")
    private Integer inspectionResult;

    /**
     * SKU明细列表
     */
    @ApiModelProperty(value = "SKU明细列表")
    private List<WmsOutQualityInspectionProductSku> skuList;

}
