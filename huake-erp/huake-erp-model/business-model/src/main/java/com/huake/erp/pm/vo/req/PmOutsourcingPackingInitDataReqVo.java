package com.huake.erp.pm.vo.req;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2025-08-22
 */
@Getter
@Setter
public class PmOutsourcingPackingInitDataReqVo implements Serializable {

    @ApiModelProperty("委外拣配单id")
    private Long outsourcingPackingId;

    @ApiModelProperty("委外发料单id")
    private Long sourceOrderId;

    @ApiModelProperty("委外发料单类型")
    private Integer sourceOrderType = BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue();

}
