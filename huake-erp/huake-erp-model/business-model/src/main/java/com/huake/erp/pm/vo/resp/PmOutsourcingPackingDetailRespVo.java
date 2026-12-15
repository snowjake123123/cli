package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.vo.req.PmOutsourcingPackingParcelGroupUpsertVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-21
 */

@Getter
@Setter
public class PmOutsourcingPackingDetailRespVo {

    @ApiModelProperty("基础信息")
    private PmOutsourcingPackingBase base;

    @ApiModelProperty("物料信息")
    private List<PmOutsourcingPackingMaterialDetailRespVo> materialList;

    @ApiModelProperty("包裹信息列表")
    private List<PmOutsourcingPackingParcelGroupUpsertVo> parcelGroupList;
}
