package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * Saga 管理端强制重试请求。
 *
 * @author 杨海生
 * @since 2026-09-11
 */
@Data
@ApiModel(value = "SagaAdminRetryReq", description = "Saga管理端强制重试请求")
public class SagaAdminRetryReq implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Saga 实例 ID；为空时处理全部退避等待实例。
     */
    @ApiModelProperty(value = "Saga实例ID；为空时处理全部退避等待实例")
    private Long sagaId;

    /**
     * 是否跳过退避等待立即重试；为空时按 true 处理。
     */
    @ApiModelProperty(value = "是否跳过退避等待立即重试，默认true")
    private Boolean force;
}
