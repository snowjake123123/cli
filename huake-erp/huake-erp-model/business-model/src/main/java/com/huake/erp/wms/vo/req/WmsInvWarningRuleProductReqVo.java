package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 库存预警规则产品关联请求VO
 *
 * @author system
 * @since 2023-04-03
 */
@Data
@ApiModel(value = "WmsInvWarningRuleProductReqVo对象", description = "库存预警规则产品关联请求VO")
public class WmsInvWarningRuleProductReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则ID
     */
    @ApiModelProperty(value = "规则ID", required = true)
    private Long ruleId;

    /**
     * 产品ID列表
     */
    @ApiModelProperty(value = "产品ID列表", required = true)
    private List<Long> pdIds;
}