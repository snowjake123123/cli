package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionSourceProducer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 新增出库检验单
 *
 * @author heyangyang
 * @since 2023-05-06
 */
@Getter
@Setter
@ApiModel(value = "WmsOutQualityInspectionVo", description = "新增出库检验单")
public class WmsOutQualityInspectionVo implements Serializable {

    /**
     * 出库检验单基础信息
     */
    @ApiModelProperty(value = "出库检验单基础信息")
    private WmsOutQualityInspection inspection;

    /**
     * 出库检验单源制单人信息
     */
    @ApiModelProperty(value = "出库检验单源制单人信息")
    private List<WmsOutQualityInspectionSourceProducer> producers;

    /**
     * 出库检验单产品信息
     */
    @ApiModelProperty(value = "出库检验单产品信息")
    private List<WmsOutQualityInspectionProduct> products;

}
