package com.huake.erp.system.api.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * WMS 在途关闭检查请求。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
public class WmsTransitDisableCheckReqDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long orgId;
}
