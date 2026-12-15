package com.huake.erp.pm.vo.resp;

import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.pm.entity.PmOutsourcingOutboundMaterial;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 委外出库单详情数据返回
 *
 * @author heyangyang
 * @since 2025-08-23
 */

@Getter
@Setter
@ApiModel(value = "PmOutsourcingOutboundDetailRespVo对象", description = "委外出库单详情数据返回")
public class PmOutsourcingOutboundDetailRespVo implements Serializable {

    @ApiModelProperty(value = "委外出库单基础信息")
    private PmOutsourcingOutboundRespVo outbound;

    @ApiModelProperty(value = "委外出库单物料信息")
    private List<PmOutsourcingOutboundMaterial> materialList;

    @ApiModelProperty("包裹信息列表")
    private List<PmOutsourcingOutboundParcelGroupRespVo> parcelGroupList;

    @ApiModelProperty(value = "委外出库单运输方案信息")
    private List<BizOrderTransPlanCard> transPlanList;

}
