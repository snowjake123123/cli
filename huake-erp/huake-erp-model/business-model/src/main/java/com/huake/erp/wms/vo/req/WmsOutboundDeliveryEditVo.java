package com.huake.erp.wms.vo.req;

import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 出库单编辑入参
 *
 * @author xiaokang
 * @since 2023-05-09
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsOutboundDeliveryEditVo", description = "出库单编辑入参 VO")
public class WmsOutboundDeliveryEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -825550457314721093L;

    @ApiModelProperty("出库单基本信息")
    private WmsOutboundDeliveryBase outboundDeliveryBase;

    /**
     * 运输方案
     */
    @ApiModelProperty(value = "运输方案卡片")
    @NotNull(message = "{NotNull.WmsOutboundDeliveryEditVo.transPlanCard}")
    private BizOrderTransPlanCard transPlanCard;


}
