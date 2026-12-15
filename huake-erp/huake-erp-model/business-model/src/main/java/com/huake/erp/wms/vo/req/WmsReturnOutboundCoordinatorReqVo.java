package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 退货出库单协作人变更类
 *
 * @author lwk
 * @since 2025-10-15
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "WmsReturnOutboundCoordinatorReqVo", description = "退货出库单协作人变更类")
public class WmsReturnOutboundCoordinatorReqVo extends BizCoordinatorReqVo implements Serializable {

    @ApiModelProperty(value = "批量查询条件")
    private WmsReturnOutboundDeliveryPageVo reqVo;
}
