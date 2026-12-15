package com.huake.erp.wms.migration.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 已完成身份、关系、数量和时间校验的普通入库来源闭合结果。
 *
 * @param ibdId        旧入库记录 ID
 * @param invId        旧库存余额 ID
 * @param relationId   旧关系记录 ID
 * @param billType     关联单据类型
 * @param billId       关联单据 ID
 * @param operateCount 入库数量
 * @param operateTime  入库生效时间
 * @param recordStatus 入库记录状态
 * @param rushBackTime 冲回时间
 * @param warehouseId  仓库 ID
 * @param positionId   仓位 ID
 * @param skuPdId      SKU ID
 * @author kimi0614
 * @since 2026-08-21
 */
public record LegacyInboundSourceClosure(Long ibdId, Long invId, Long relationId,
                                         Integer billType, Long billId,
                                         BigDecimal operateCount, LocalDateTime operateTime,
                                         Integer recordStatus, LocalDateTime rushBackTime,
                                         Long warehouseId, Long positionId, Long skuPdId) {
}

