package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 批量启用/禁用库存预警规则请求VO
 *
 * @author system
 * @since 2026-01-22
 */
@Data
@ApiModel(value = "WmsInvWarningRuleToggleReqVo对象", description = "批量启用/禁用库存预警规则请求")
public class WmsInvWarningRuleToggleReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 规则ID列表
     */
    @ApiModelProperty(value = "规则ID列表")
    private List<Long> ids;

    /**
     * 是否启用（1-启用，0-禁用）
     */
    @ApiModelProperty(value = "是否启用（1-启用，0-禁用）")
    private Integer isEnabled;

}
