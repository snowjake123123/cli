package com.huake.erp.wms.util;

import com.huake.erp.pm.entity.PmOutsourcingEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsOtherInPositionSel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 入库仓位批次展示转换工具。
 *
 * @author 杨海生
 * @since 2026-08-21
 */
public final class WmsInboundBatchDisplayUtil {

    private WmsInboundBatchDisplayUtil() {
    }

    /**
     * 按仓位合并采购入库仓位，并置空批次号与生产日期、失效日期等批次展示字段。
     *
     * @param positions 仓位明细
     * @return 合并后的仓位明细
     */
    public static List<WmsEntryPositionSel> mergeEntryPositions(List<WmsEntryPositionSel> positions) {
        if (positions == null || positions.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, WmsEntryPositionSel> grouped = new LinkedHashMap<>();
        for (WmsEntryPositionSel position : positions) {
            WmsEntryPositionSel target = grouped.computeIfAbsent(position.getPositionId(), key -> position);
            if (target != position) {
                target.setCount(sum(target.getCount(), position.getCount()));
            }
            clearBatchFields(position);
        }
        return new ArrayList<>(grouped.values());
    }

    /**
     * 按仓位合并生产入库仓位，并置空批次号与生产日期、失效日期等批次展示字段。
     *
     * @param positions 仓位明细
     * @return 合并后的仓位明细
     */
    public static List<PmProductionEntryPositionSel> mergeProductionPositions(
            List<PmProductionEntryPositionSel> positions) {
        if (positions == null || positions.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, PmProductionEntryPositionSel> grouped = new LinkedHashMap<>();
        for (PmProductionEntryPositionSel position : positions) {
            PmProductionEntryPositionSel target = grouped.computeIfAbsent(position.getPositionId(), key -> position);
            if (target != position) {
                target.setCount(sum(target.getCount(), position.getCount()));
            }
            clearBatchFields(position);
        }
        return new ArrayList<>(grouped.values());
    }

    /**
     * 按仓位合并委外入库仓位，并置空批次号与生产日期、失效日期等批次展示字段。
     *
     * @param positions 仓位明细
     * @return 合并后的仓位明细
     */
    public static List<PmOutsourcingEntryPositionSel> mergeOutsourcingPositions(
            List<PmOutsourcingEntryPositionSel> positions) {
        if (positions == null || positions.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, PmOutsourcingEntryPositionSel> grouped = new LinkedHashMap<>();
        for (PmOutsourcingEntryPositionSel position : positions) {
            PmOutsourcingEntryPositionSel target = grouped.computeIfAbsent(position.getPositionId(), key -> position);
            if (target != position) {
                target.setCount(sum(target.getCount(), position.getCount()));
            }
            clearBatchFields(position);
        }
        return new ArrayList<>(grouped.values());
    }

    /**
     * 按仓位合并其它入库仓位，并置空批次号与生产日期、失效日期等批次展示字段。
     *
     * @param positions 仓位明细
     * @return 合并后的仓位明细
     */
    public static List<WmsOtherInPositionSel> mergeOtherInPositions(List<WmsOtherInPositionSel> positions) {
        if (positions == null || positions.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, WmsOtherInPositionSel> grouped = new LinkedHashMap<>();
        for (WmsOtherInPositionSel position : positions) {
            WmsOtherInPositionSel target = grouped.computeIfAbsent(position.getPositionId(), key -> position);
            if (target != position) {
                target.setCount(sum(target.getCount(), position.getCount()));
            }
            // 批次关闭时生产日期、失效日期无业务含义，一并置空不展示
            position.setSystemBatchNo(null);
            position.setSystemBatchType(null);
            position.setExternalBatchNo(null);
            position.setProductionDate(null);
            position.setExpiryDate(null);
        }
        return new ArrayList<>(grouped.values());
    }

    private static void clearBatchFields(WmsEntryPositionSel position) {
        position.setSystemBatchNo(null);
        position.setSystemBatchType(null);
        position.setExternalBatchNo(null);
        position.setSourceReceiptBatchKey(null);
        // 批次关闭时生产日期、失效日期无业务含义，一并置空不展示
        position.setProductionDate(null);
        position.setExpiryDate(null);
    }

    private static void clearBatchFields(PmProductionEntryPositionSel position) {
        position.setSystemBatchNo(null);
        position.setSystemBatchType(null);
        position.setExternalBatchNo(null);
        position.setSourceReceiptBatchKey(null);
        // 批次关闭时生产日期、失效日期无业务含义，一并置空不展示
        position.setProductionDate(null);
        position.setExpiryDate(null);
    }

    private static void clearBatchFields(PmOutsourcingEntryPositionSel position) {
        position.setSystemBatchNo(null);
        position.setSystemBatchType(null);
        position.setExternalBatchNo(null);
        position.setSourceReceiptBatchKey(null);
        // 批次关闭时生产日期、失效日期无业务含义，一并置空不展示
        position.setProductionDate(null);
        position.setExpiryDate(null);
    }

    private static BigDecimal sum(BigDecimal left, BigDecimal right) {
        return (left == null ? BigDecimal.ZERO : left).add(right == null ? BigDecimal.ZERO : right);
    }
}
