package com.huake.erp.pm.vo.req;

import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.entity.PmOutsourcingPackingMaterial;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-21
 */
@Getter
@Setter
public class PmOutsourcingPackingUpsertVo implements Serializable {

    @ApiModelProperty("委外拣配单基础信息")
    private PmOutsourcingPackingBase base;

    @ApiModelProperty("委外拣配单物料信息")
    private List<PmOutsourcingPackingMaterial> meterialList;

    @ApiModelProperty("包裹信息列表")
    private List<PmOutsourcingPackingParcelGroupUpsertVo> parcelGroupList;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;
}
