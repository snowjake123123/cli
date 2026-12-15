package com.huake.erp.business.internal.model;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 计算销售变更数量时使用的入库产品明细；已完成批次只读取、不修改。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param entryType 入库业务类型
 * @param entryId 入库单主键
 * @param sourceOrderType 来源供货订单类型
 * @param sourceOrderId 来源供货订单主键
 * @param productId 入库产品行主键
 * @param spuSnapshotId 原产品快照ID
 * @param skuSnapshotId 原SKU快照ID
 * @param needFreezeQuantity 尚未入库、仍为本销售保留的供货数量
 * @param billStatus 入库单据状态
 * @param noticeId 当前绑定的工厂发货单ID，普通入库为空
 * @param factoryDirect 入库单是否标记为工厂直发；此标记不能证明实际入库已经完成
 * @param parentProductId 欠入父产品行主键
 * @param unreceivedQuantity 采购或生产合同中尚未实际入库的数量
 * @param receivedQuantity 本批实际入库数量，未完成草稿的预填数量不计入
 * @param createTime 原入库草稿创建时间
 */
public record SaleChangeEntryLine(
        Integer entryType,
        Long entryId,
        Integer sourceOrderType,
        Long sourceOrderId,
        Long productId,
        Long spuSnapshotId,
        Long skuSnapshotId,
        BigDecimal needFreezeQuantity,
        Integer billStatus,
        Long noticeId,
        Boolean factoryDirect,
        Long parentProductId,
        BigDecimal unreceivedQuantity,
        BigDecimal receivedQuantity,
        Date createTime) {
}
