package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存预警规则产品查询请求VO
 *
 * @author system
 * @since 2024-01-20
 */
@Data
@ApiModel(value = "WmsInvWarningRuleProductsQueryReqVo对象", description = "库存预警规则产品查询请求VO")
public class WmsInvWarningRuleProductsQueryReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则ID
     */
    @ApiModelProperty(value = "规则ID", required = true)
    private Long ruleId;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
