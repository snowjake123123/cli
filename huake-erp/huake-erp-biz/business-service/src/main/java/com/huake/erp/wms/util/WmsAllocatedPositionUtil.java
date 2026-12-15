package com.huake.erp.wms.util;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryDetailRespVo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * WMS 行级分配事实的仓库仓位批次明细组装工具。
 *
 * <p>将行级分配明细聚合为弹窗消费的批次明细行（allocationDetails，
 * 含仓库、仓位、双批次与效期）与数量合计，数量按有效分配数量累计。</p>
 *
 * @author 杨海生
 * @since 2026-08-22
 */
public final class WmsAllocatedPositionUtil {

    /**
     * 效期状态：1 正常。
     */
    private static final int EXPIRY_STATUS_NORMAL = 1;

    /**
     * 效期状态：2 已过期。
     */
    private static final int EXPIRY_STATUS_EXPIRED = 2;

    private WmsAllocatedPositionUtil() {
    }

    /**
     * 按仓库、仓位、批次聚合分配数量，并按单据提交状态解析剩余有效天数与效期状态。
     *
     * <p>未提交单据保持 WMS 返回的实时剩余天数；已提交单据改用失效日期减单据更新时间
     * 重算，效期状态同基准日重判，保证查看态数值不再随当天推移而变化。</p>
     *
     * @param allocations            WMS 行级分配明细
     * @param batchManagementEnabled 是否启用批次管理
     * @param submittedDate         单据更新时间，作为已提交单据的剩余天数基准日
     * @param submitted             单据是否已提交
     * @return 批次明细行列表，本次分配数量为该批次有效分配合计
     */
    public static List<WmsAllocatedInventoryDetailRespVo> buildAllocationDetails(
            List<AllocatedInventoryRespDto> allocations, boolean batchManagementEnabled,
            LocalDate submittedDate, boolean submitted) {
        if (CollUtil.isEmpty(allocations)) {
            return List.of();
        }
        Map<String, WmsAllocatedInventoryDetailRespVo> detailByBatchKey = new LinkedHashMap<>();
        for (AllocatedInventoryRespDto allocation : allocations) {
            BigDecimal quantity = effectiveQuantity(allocation);
            if (quantity.signum() <= 0) {
                continue;
            }
            // 同一仓库、仓位、批次的多次分配合并为一行批次明细
            String batchKey = allocation.getWarehouseType() + "|" + allocation.getWarehouseId()
                    + "|" + allocation.getPositionId() + "|" + allocation.getSystemBatchNo()
                    + "|" + allocation.getExternalBatchNo();
            WmsAllocatedInventoryDetailRespVo detail = detailByBatchKey.computeIfAbsent(batchKey,
                    ignored -> buildAllocationDetailRow(allocation));
            detail.setAllocatedQuantity(positive(detail.getAllocatedQuantity()).add(quantity));
        }
        List<WmsAllocatedInventoryDetailRespVo> details = new ArrayList<>(detailByBatchKey.values());
        applyBatchDisplay(details, batchManagementEnabled);
        applyRemainingDays(details, submittedDate, submitted);
        return details;
    }

    /**
     * 按单据提交状态统一重算批次明细的剩余有效天数与效期状态。
     *
     * <p>未提交单据保持 WMS 返回的实时值（分配编辑时看到实时剩余天数）；
     * 已提交单据按失效日期减单据更新时间重算，且效期状态改用同一基准日重判，
     * 保证两字段在查看态始终一致（如提交时未过期、如今已过期时，
     * 剩余天数与状态均按提交时点展示）。未提交单据的效期状态保持 WMS 实时判定。</p>
     *
     * @param details       批次明细行
     * @param submittedDate 单据更新时间，作为已提交单据的基准日
     * @param submitted     单据是否已提交
     */
    public static void applyRemainingDays(List<WmsAllocatedInventoryDetailRespVo> details,
                                          LocalDate submittedDate, boolean submitted) {
        if (CollUtil.isEmpty(details)) {
            return;
        }
        details.forEach(detail -> {
            detail.setRemainingDays(resolveRemainingDays(
                    detail.getExpiryDate(), detail.getRemainingDays(), submittedDate, submitted));
            Integer frozenStatus = resolveExpiryStatus(detail.getExpiryDate(), submittedDate, submitted);
            if (frozenStatus != null) {
                detail.setExpiryStatus(frozenStatus);
            }
        });
    }

    /**
     * 按单据提交状态解析剩余有效天数。
     *
     * <p>未提交单据直接用 WMS 返回的实时剩余天数（失效日期减当前日期，已过期钳 0）；
     * 已提交且能取得基准日时，改为失效日期减基准日的自然日差并钳 0。
     * 失效日期为空时返回 null 表示效期未知，与已过期返回 0 语义不同，不得混用。</p>
     *
     * @param expiryDate       失效日期
     * @param wmsRemainingDays WMS 返回的实时剩余天数
     * @param submittedDate    单据更新时间，作为已提交单据的基准日
     * @param submitted        单据是否已提交
     * @return 剩余有效天数，失效日期为空时为 null
     */
    public static Integer resolveRemainingDays(LocalDate expiryDate, Integer wmsRemainingDays,
                                               LocalDate submittedDate, boolean submitted) {
        if (expiryDate == null) {
            return null;
        }
        if (submitted && submittedDate != null) {
            return clampZero(ChronoUnit.DAYS.between(submittedDate, expiryDate));
        }
        return wmsRemainingDays;
    }

    /**
     * 按单据提交基准日解析效期状态。
     *
     * <p>已提交单据的效期状态与剩余有效天数使用同一基准日重判，保证两字段一致；
     * 失效日期为空、未提交或基准日缺失时返回 null，调用方保持原有效期状态不变
     * （未提交单据沿用 WMS 实时判定，可继续提示当前已过期的货源）。</p>
     *
     * @param expiryDate    失效日期
     * @param submittedDate 单据更新时间，作为已提交单据的基准日
     * @param submitted     单据是否已提交
     * @return 效期状态（1 正常 2 已过期），无需重判时为 null
     */
    public static Integer resolveExpiryStatus(LocalDate expiryDate, LocalDate submittedDate, boolean submitted) {
        if (expiryDate == null || !submitted || submittedDate == null) {
            return null;
        }
        return expiryDate.isBefore(submittedDate) ? EXPIRY_STATUS_EXPIRED : EXPIRY_STATUS_NORMAL;
    }

    /**
     * 自然日差钳 0：已过期与基准日当天均返回 0。
     *
     * @param days 自然日差
     * @return 非负天数
     */
    private static int clampZero(long days) {
        return Math.max(0, Math.toIntExact(days));
    }

    /**
     * 将单据更新时间的毫秒时间戳转换为基准日期。
     *
     * @param updateTimeMillis 更新时间的毫秒时间戳
     * @return 基准日期，入参为空时返回 null
     */
    public static LocalDate toBaseDate(Long updateTimeMillis) {
        if (updateTimeMillis == null) {
            return null;
        }
        return toBaseDate(new Date(updateTimeMillis));
    }

    /**
     * 将单据更新时间转换为基准日期。
     *
     * @param updateTime 更新时间
     * @return 基准日期，入参为空时返回 null
     */
    public static LocalDate toBaseDate(Date updateTime) {
        if (updateTime == null) {
            return null;
        }
        return updateTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /**
     * 批次管理关闭时清空仓库仓位明细中的批次与效期展示字段。
     *
     * <p>仅处理 ERP 响应对象，不修改 WMS 库存与批次追溯事实。</p>
     *
     * @param details                 仓库仓位分配明细
     * @param batchManagementEnabled 是否启用批次管理
     */
    public static void applyBatchDisplay(
            List<WmsAllocatedInventoryDetailRespVo> details, boolean batchManagementEnabled) {
        if (batchManagementEnabled || CollUtil.isEmpty(details)) {
            return;
        }
        details.forEach(WmsAllocatedPositionUtil::clearBatchDisplayFields);
    }

    /**
     * 统计分配明细的已拣待发数量合计。
     *
     * @param allocations WMS 行级分配明细
     * @return 已拣待发数量合计
     */
    public static BigDecimal sumPickedPendingQuantity(List<AllocatedInventoryRespDto> allocations) {
        if (CollUtil.isEmpty(allocations)) {
            return BigDecimal.ZERO;
        }
        BigDecimal pickedQuantity = BigDecimal.ZERO;
        for (AllocatedInventoryRespDto allocation : allocations) {
            pickedQuantity = pickedQuantity.add(positive(allocation.getPickedPendingQty()));
        }
        return pickedQuantity;
    }

    /**
     * 统计分配明细的有效数量合计。
     *
     * @param allocations WMS 行级分配明细
     * @return 有效数量合计
     */
    public static BigDecimal sumEffectiveQuantity(List<AllocatedInventoryRespDto> allocations) {
        if (CollUtil.isEmpty(allocations)) {
            return BigDecimal.ZERO;
        }
        BigDecimal effectiveQuantity = BigDecimal.ZERO;
        for (AllocatedInventoryRespDto allocation : allocations) {
            effectiveQuantity = effectiveQuantity.add(effectiveQuantity(allocation));
        }
        return effectiveQuantity;
    }

    /**
     * 由 WMS 分配明细构建批次明细行（数量初始为 0，由调用方按批次键累计）。
     *
     * @param allocation WMS 分配明细
     * @return 批次明细行
     */
    private static WmsAllocatedInventoryDetailRespVo buildAllocationDetailRow(AllocatedInventoryRespDto allocation) {
        WmsAllocatedInventoryDetailRespVo detail = new WmsAllocatedInventoryDetailRespVo();
        detail.setWarehouseType(allocation.getWarehouseType());
        detail.setWarehouseId(allocation.getWarehouseId());
        detail.setWarehouseName(displayName(allocation.getWarehouseName(), allocation.getWarehouseCode(),
                allocation.getWarehouseId()));
        detail.setPositionId(allocation.getPositionId());
        detail.setPositionCode(allocation.getPositionCode());
        detail.setPositionName(displayName(allocation.getPositionName(), allocation.getPositionCode(),
                allocation.getPositionId()));
        detail.setSystemBatchNo(allocation.getSystemBatchNo());
        detail.setExternalBatchNo(allocation.getExternalBatchNo());
        detail.setProductionDate(allocation.getProductionDate());
        detail.setExpiryDate(allocation.getExpiryDate());
        detail.setRemainingDays(allocation.getRemainingDays());
        detail.setExpiryStatus(allocation.getExpiryStatus());
        detail.setAllocatedQuantity(BigDecimal.ZERO);
        return detail;
    }

    /**
     * ID 为 0 时返回空名称；否则名称、编码都为空时回退为 ID 字符串。
     *
     * @param name 名称
     * @param code 编码
     * @param id   ID
     * @return 展示名称
     */
    private static String displayName(String name, String code, Long id) {
        if (Long.valueOf(0L).equals(id)) {
            return "";
        }
        if (name != null && !name.isBlank()) {
            return name;
        }
        if (code != null && !code.isBlank()) {
            return code;
        }
        return String.valueOf(Objects.requireNonNullElse(id, 0L));
    }

    /**
     * 计算分配行的有效数量。
     *
     * @param allocation WMS 分配明细
     * @return 有效数量
     */
    private static BigDecimal effectiveQuantity(AllocatedInventoryRespDto allocation) {
        return positive(allocation.getEffectiveAllocationQty());
    }

    /**
     * 空数量按 0 处理并截断负数。
     *
     * @param value 数量
     * @return 非负数量
     */
    private static BigDecimal positive(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.max(BigDecimal.ZERO);
    }

    private static void clearBatchDisplayFields(WmsAllocatedInventoryDetailRespVo detail) {
        detail.setSystemBatchNo(null);
        detail.setSystemBatchType(null);
        detail.setExternalBatchNo(null);
        detail.setProductionDate(null);
        detail.setExpiryDate(null);
        detail.setRemainingDays(null);
    }
}
