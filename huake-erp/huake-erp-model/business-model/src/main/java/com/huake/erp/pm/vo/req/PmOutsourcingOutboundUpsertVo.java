package com.huake.erp.pm.vo.req;

import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.wms.entity.WmsOrderRemark;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 委外出库单 新增/修改
 *
 * @author heyangyang
 * @since 2025-08-23
 */

@Getter
@Setter
public class PmOutsourcingOutboundUpsertVo implements Serializable {

    @ApiModelProperty("委外出库单")
    @NotNull(message = "{NotNull.PmOutsourcingOutboundUpsertVo.outbound}")
    @Valid
    private PmOutsourcingOutbound outbound;

    @ApiModelProperty("运输方案调整")
    BizOrderTransPlanEditVo transPlanEditVo;

    @ApiModelProperty("单据传递备注信息")
    private List<WmsOrderRemark> wmsOrderRemark;

}
