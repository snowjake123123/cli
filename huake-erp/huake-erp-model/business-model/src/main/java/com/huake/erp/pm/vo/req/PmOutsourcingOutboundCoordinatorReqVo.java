package com.huake.erp.pm.vo.req;

import com.huake.erp.model.base.vo.BizCoordinatorReqVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 委外出库单协作人变更类
 *
 * @author heyangyang
 * @since 2025-08-23
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingOutboundCoordinatorReqVo", description = "委外出库单协作人变更类")
public class PmOutsourcingOutboundCoordinatorReqVo extends BizCoordinatorReqVo implements Serializable {

    @ApiModelProperty(value = "批量查询条件")
    private PmOutsourcingOutboundPageReqVo pmOutsourcingOutboundPageReqVo;
}
