package com.huake.erp.system.api.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * WMS 在途关闭检查响应。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
public class WmsTransitDisableCheckRespDto implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private Long orgId;
    private Integer activeInTransitCount;
    private BigDecimal remainingInTransitQty;
    private BigDecimal purchaseRemainingQty;
    private BigDecimal productionRemainingQty;
    private BigDecimal outsourcingRemainingQty;
    private BigDecimal transferRemainingQty;
    private Integer partiallyReceivedCount;
    private Integer pendingWmsOperationCount;
    private Boolean canDisable;
    private List<String> blockingItems;
    private Boolean moreBlockingItemFlag;
    private LocalDateTime checkedAt;
}
