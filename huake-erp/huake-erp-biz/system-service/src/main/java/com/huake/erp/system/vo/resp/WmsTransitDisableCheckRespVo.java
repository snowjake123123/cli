package com.huake.erp.system.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 在途关闭聚合检查响应。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
public class WmsTransitDisableCheckRespVo {

    private Boolean canDisable;
    private Integer pendingDispatchCount;
    private Integer activeInTransitCount;
    private BigDecimal remainingInTransitQty;
    private BigDecimal purchaseRemainingQty;
    private BigDecimal productionRemainingQty;
    private BigDecimal outsourcingRemainingQty;
    private BigDecimal transferRemainingQty;
    private Integer partiallyReceivedCount;
    private Integer pendingWmsOperationCount;
    private Integer unfinishedReceiptRelationCount;
    private List<String> blockingItems;
    private Boolean moreBlockingItemFlag;
    private LocalDateTime checkedAt;
}
