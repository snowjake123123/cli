package com.huake.erp.wms.vo.resp;

import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.vo.req.WmsPackingUpdateParcelGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * 出库单详情
 *
 * @author xiaokang
 * @since 2023-05-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsOutboundDeliveryVo", description = "出库单详情 VO")
public class WmsOutboundDeliveryVo extends PrintModel {

    @Serial
    private static final long serialVersionUID = -825550457314721093L;

    @ApiModelProperty("出库单基本信息")
    private WmsOutboundDeliveryBase outboundDeliveryBase;

    /**
     * 运输方案
     */
    @ApiModelProperty(value = "运输方案卡片")
    @NotNull(message = "{NotNull.WmsOutboundDeliveryVo.transPlanCard}")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty("产品信息")
    private List<WmsOutboundProductVo> products = Lists.newArrayList();

    @ApiModelProperty("拣配包装单包裹组信息")
    private List<WmsPackingUpdateParcelGroup> parcels = Lists.newArrayList();


    @ApiModelProperty("拣配包装单包裹信息")
    private List<DownListVo> transPlanParcels = Lists.newArrayList();

}
